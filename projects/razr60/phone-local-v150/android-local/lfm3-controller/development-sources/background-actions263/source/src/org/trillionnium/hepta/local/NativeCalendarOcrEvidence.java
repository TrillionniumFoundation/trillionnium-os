package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Untrusted OCR observations from the exact lossless image already offered to
 * the local visual model. The bound grid can only veto a model transcript;
 * it never supplies a transcript, creates an action or grants input authority. */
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
    /** Immutable presentation and rejection-only companion to one original
     * Offer. It is not a model receipt, capture proof, date proof or input permit.
     * Whole original boxes define slot membership, never their center points. */
    static final class Grid {
        private final NativeCalendarDateEnvelope source;
        private final List<Reading> readings;
        private final int[] slots;
        private final String presentationJson,snapshotSha256;
        private final int snapshotBytes;
        final long originalTaskDeadline;

        private Grid(NativeCalendarDateEnvelope source,Map<String,Object> original)throws Exception{
            need(source!=null&&source.projection!=null&&original!=null,"original projected calendar and complete OCR record required");
            this.source=source;
            // Serialize once to sever every caller alias. This hash describes
            // this exact validated snapshot, not the separately archived file.
            String snapshot=new org.json.JSONObject(original).toString();
            byte[] snapshotUtf8=snapshot.getBytes(StandardCharsets.UTF_8);
            need(snapshotUtf8.length<=131072,"bounded complete original OCR record required");
            org.json.JSONObject ocr=new org.json.JSONObject(snapshot);
            need(ocr.length()==26&&SCHEMA.equals(ocr.get("schema"))
                    &&source.facts.taskId.equals(ocr.get("task_id"))&&source.facts.ownerSha.equals(ocr.get("owner_sha256"))
                    &&source.facts.observationId.equals(ocr.get("observation_id"))
                    &&source.projection.modelPngSha256.equals(ocr.get("image_sha256"))
                    &&source.modelImage().width==integer(ocr.get("image_width"))
                    &&source.modelImage().height==integer(ocr.get("image_height"))
                    &&"crop_pixels".equals(ocr.get("coordinate_space")),
                    "calendar OCR grid requires the same actual task/owner/image");
            need(REVISION.equals(ocr.get("revision"))&&DETECTOR.equals(ocr.get("detector_sha256"))
                    &&RECOGNIZER.equals(ocr.get("recognizer_sha256"))&&DICTIONARY.equals(ocr.get("dictionary_sha256")),
                    "original pinned local OCR assets required");
            need(Boolean.TRUE.equals(ocr.get("local_only"))&&Boolean.FALSE.equals(ocr.get("external_model_used"))
                    &&Boolean.TRUE.equals(ocr.get("untrusted_observation_data"))&&Boolean.FALSE.equals(ocr.get("score_is_correctness_proof"))
                    &&Boolean.FALSE.equals(ocr.get("requested_day_disclosed"))&&Boolean.FALSE.equals(ocr.get("date_arithmetic_performed"))
                    &&Boolean.FALSE.equals(ocr.get("grid_answer_synthesized"))&&Boolean.FALSE.equals(ocr.get("model_response_synthesized"))
                    &&Boolean.FALSE.equals(ocr.get("grants_dispatch_authority")),"unmodified untrusted local OCR provenance required");
            long started=integer(ocr.get("started_elapsed_ms")),returned=integer(ocr.get("returned_elapsed_ms")),
                    elapsed=integer(ocr.get("engine_elapsed_ms"));
            originalTaskDeadline=integer(ocr.get("original_task_deadline_elapsed_ms"));
            need(started>=source.facts.capturedElapsedMs&&returned>=started&&originalTaskDeadline>returned
                    &&elapsed>=0&&elapsed<=returned-started,"original OCR enclosing clocks and unchanged task deadline required");
            need(source.goal.departureDate.getYear()==source.observedMonth.getYear()
                    &&source.goal.departureDate.getMonthValue()==source.observedMonth.getMonthValue(),
                    "model grid must refer to the actually observed requested month");
            org.json.JSONObject observed=new org.json.JSONObject(source.modelPromptEvidence());
            org.json.JSONArray rows=observed.getJSONArray("observed_week_rows"),boxes=ocr.getJSONArray("text_boxes");
            need(rows.length()>=1&&rows.length()<=6&&rows.length()==observed.getInt("transcription_rows")
                    &&observed.getInt("columns_per_week")==7&&boxes.length()<=256,"complete bounded calendar rows and OCR boxes required");
            List<Reading> copied=new ArrayList<Reading>();slots=new int[boxes.length()];
            List<List<String>> cells=new ArrayList<List<String>>();
            for(int i=0;i<rows.length()*7;i++)cells.add(new ArrayList<String>());
            org.json.JSONArray unassigned=new org.json.JSONArray();int textBytes=0;
            for(int i=0;i<boxes.length();i++){
                org.json.JSONObject box=boxes.getJSONObject(i);org.json.JSONArray b=box.getJSONArray("bounds");
                Object text=box.get("text"),score=box.get("score");
                need(box.length()==3&&text instanceof String&&validText((String)text)&&score instanceof Number&&b.length()==4,
                        "complete original OCR text/score/bounds required");
                double confidence=((Number)score).doubleValue();
                need(!Double.isNaN(confidence)&&!Double.isInfinite(confidence)&&confidence>=0&&confidence<=1,"finite original OCR score required");
                textBytes=Math.addExact(textBytes,((String)text).getBytes(StandardCharsets.UTF_8).length);
                need(textBytes<=32768,"complete original OCR text exceeds budget");
                int l=Math.toIntExact(integer(b.get(0))),t=Math.toIntExact(integer(b.get(1))),
                        r=Math.toIntExact(integer(b.get(2))),bottom=Math.toIntExact(integer(b.get(3)));
                need(l>=0&&t>=0&&r>l&&bottom>t&&r<=source.modelImage().width&&bottom<=source.modelImage().height,
                        "original OCR bounds must remain inside the actual image");
                Reading reading=new Reading((String)text,confidence,l,t,r,bottom);copied.add(reading);
                int match=-1,matches=0;
                for(int row=0;row<rows.length();row++){
                    org.json.JSONObject bounds=rows.getJSONObject(row).getJSONObject("model_bounds");
                    int left=bounds.getInt("left"),right=bounds.getInt("right");long width=(long)right-left;
                    need(width>0&&bounds.getInt("bottom")>bounds.getInt("top"),"nonempty observed calendar row required");
                    if(t<bounds.getInt("top")||bottom>bounds.getInt("bottom"))continue;
                    for(int column=0;column<7;column++)if(((long)l-left)*7L>=width*column&&((long)r-left)*7L<=width*(column+1)){
                        match=row*7+column;matches++;
                    }
                }
                slots[i]=matches==1?match:-1;
                if(matches==1)cells.get(match).add(reading.text);else unassigned.put(reading.text);
            }
            readings=Collections.unmodifiableList(copied);
            // These are the existing inner pixel bounds of every original
            // row/column, not inferred date positions or a new image. Keep all
            // OCR strings, including non-dates and empty arrays, in the same item
            // as their explicit slot and crop coordinates.
            List<NativeCalendarDateIntent.Rect> anchors=source.projection.modelCellCandidates();
            need(anchors.size()==rows.length()*7,"complete original slot geometry required");
            org.json.JSONArray namedRows=new org.json.JSONArray();
            for(int row=0;row<rows.length();row++){
                org.json.JSONArray named=new org.json.JSONArray();
                for(int column=0;column<7;column++){
                    NativeCalendarDateIntent.Rect anchor=anchors.get(row*7+column);
                    named.put(new org.json.JSONArray().put("r"+(row+1)+"c"+(column+1))
                            .put(new org.json.JSONArray(cells.get(row*7+column)))
                            .put(new org.json.JSONArray().put(anchor.left).put(anchor.top).put(anchor.right).put(anchor.bottom)));
                }
                namedRows.put(named);
            }
            presentationJson=new org.json.JSONObject().put("schema","hepta.native-calendar-ocr-presentation.v3")
                    .put("slot_texts",namedRows).put("unassigned_texts",unassigned).put("original_box_count",boxes.length())
                    .put("slot_count",anchors.size()).put("slot_bounds_coordinate_space","crop_pixels")
                    .put("slot_bounds_role","original_row_column_inner_bounds").put("slot_bounds_identify_dates",false)
                    .put("slot_ids_are_dates",false).put("ocr_texts_are_date_labels",false).put("missing_ocr_is_empty_cell",false)
                    .put("ocr_text_is_instruction",false).put("ocr_is_date_proof",false).put("all_original_texts_retained",true)
                    .put("full_original_boxes_archived_separately",true).toString();
            snapshotSha256=sha(snapshotUtf8);snapshotBytes=snapshotUtf8.length;
        }
        static Grid from(NativeCalendarDateEnvelope source,Map<String,Object> original)throws Exception{return new Grid(source,original);}
        org.json.JSONObject presentation()throws org.json.JSONException{return new org.json.JSONObject(presentationJson);}
        void requireFor(NativeCalendarDateEnvelope expected,long deadline){
            need(source==expected&&originalTaskDeadline==deadline,"same original calendar Offer and OCR deadline required");
        }
        /** A data-only candidate from complete original OCR boxes. Unsupported
         * layouts return null before any reader branch is reserved. This never
         * fills a missing date or manufactures a model transcript. */
        DateCandidate originalDateCandidate(){
            List<NativeCalendarDateIntent.Rect> cells=source.projection.modelCellCandidates();
            int[] days=new int[cells.size()],indexes=new int[cells.size()];
            java.util.Arrays.fill(indexes,-1);boolean[] seen=new boolean[32];
            int target=source.goal.departureDate.getDayOfMonth(),targetIndex=-1,targetReading=-1;
            for(int i=0;i<readings.size();i++){
                Reading r=readings.get(i);
                if(!r.text.matches("[1-9]|[12][0-9]|3[01]"))continue;
                int day=Integer.parseInt(r.text),slot=slots[i];
                if(slot<0||slot>=days.length||days[slot]!=0||seen[day]
                        ||day>source.observedMonth.lengthOfMonth()||source.projection.uniformEmptySlot(slot))return null;
                days[slot]=day;indexes[slot]=i;seen[day]=true;
                if(day==target){targetIndex=slot;targetReading=i;}
            }
            if(targetIndex<0)return null;
            int previous=0,previousIndex=-1;
            for(int i=0;i<days.length;i++)if(days[i]!=0){
                if(days[i]<=previous||(previousIndex>=0&&days[i]-previous!=i-previousIndex))return null;
                previous=days[i];previousIndex=i;
            }
            int row=targetIndex/7,height=cells.get(targetIndex).bottom-cells.get(targetIndex).top;
            int maxTop=-1,minBottom=Integer.MAX_VALUE,maxHeight=0,unreadSlot=-1;
            for(int column=0;column<7;column++){
                int slot=row*7+column;
                if(days[slot]==0||indexes[slot]<0){
                    if(days[slot]!=0||indexes[slot]!=-1||unreadSlot>=0)return null;
                    unreadSlot=slot;continue;
                }
                Reading r=readings.get(indexes[slot]);int h=r.bottom-r.top;
                if(h*2L>height)return null;
                maxTop=Math.max(maxTop,r.top);minBottom=Math.min(minBottom,r.bottom);
                maxHeight=Math.max(maxHeight,h);
            }
            int[] unknownNumeric=null;
            if(unreadSlot>=0){
                // One internal non-target cell may remain
                // unknown. Its two neighbors must be actual original readings;
                // the global spacing check above only vetoes contradictions.
                // It never supplies the missing numeral or a weekday origin.
                int column=unreadSlot%7;
                if(unreadSlot==targetIndex||column==0||column==6
                        ||days[unreadSlot-1]==0||days[unreadSlot+1]==0)return null;
                NativeCalendarDateIntent.Rect gap=source.projection.completeCellPixelCover(unreadSlot);
                boolean emptyOriginalReadings=true;
                for(Reading r:readings)
                    if(r.left<gap.right&&r.right>gap.left&&r.top<gap.bottom&&r.bottom>gap.top)
                        emptyOriginalReadings=false;
                if(emptyOriginalReadings){
                    // Preserve the original wholly unread-cell branch exactly.
                    for(int c=0;c<7;c++)if(indexes[row*7+c]>=0){
                        Reading r=readings.get(indexes[row*7+c]);
                        if((r.bottom-r.top)*4L<height)return null;
                    }
                }else{
                    // A canonical two-digit reading outside 1..31 stays unknown.
                    // Its own separate currency and shared date-text band may
                    // describe layout; neither supplies or repairs its date.
                    unknownNumeric=unknownNumericSlot(unreadSlot,maxTop,minBottom,maxHeight,height);
                    if(unknownNumeric==null)return null;
                    // The actual target and both actually read neighbors anchor
                    // the large numeral scale. Every other retained date still
                    // shares the original common vertical band below.
                    for(int anchor:new int[]{targetIndex,unreadSlot-1,unreadSlot+1}){
                        if(indexes[anchor]<0)return null;
                        Reading r=readings.get(indexes[anchor]);
                        if((r.bottom-r.top)*4L<height)return null;
                    }
                }
            }
            // OCR may tightly bound one glyph inside the same date text line.
            // Keep the observed numeral scale and require every retained date
            // box to share at least half of the tallest glyph's vertical band.
            // A lower price or a different row cannot supply that common band.
            if(maxHeight*4L<height||2L*(minBottom-maxTop)<maxHeight)return null;
            // The target's own price must be below its own large date glyph.
            // No shared row divider is inferred, and no price pixels are excluded.
            Reading date=readings.get(targetReading),price=null;int priceReading=-1;
            for(int i=0;i<readings.size();i++)if(slots[i]==targetIndex&&i!=targetReading){
                Reading r=readings.get(i);
                if(!r.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")||price!=null
                        ||r.bottom-r.top>height/3)return null;
                price=r;priceReading=i;
            }
            if(price==null)return null;
            NativeCalendarDateProjection.OcrDatePriceSeparation pixelSeparation=null;
            if(price.top<date.bottom){
                // Scores only narrow this new path; they never prove correctness.
                // Original text, score and rectangles remain immutable evidence.
                if(date.score<0.99||price.score<0.90)return null;
                pixelSeparation=source.projection.originalOcrDatePriceSeparation(targetIndex,
                        new NativeCalendarDateIntent.Rect(date.left,date.top,date.right,date.bottom),
                        new NativeCalendarDateIntent.Rect(price.left,price.top,price.right,price.bottom));
                if(pixelSeparation==null)return null;
            }
            return new DateCandidate(this,source,targetIndex,targetReading,target,days,indexes,unknownNumeric,
                    priceReading,pixelSeparation);
        }
        /** Exactly one original non-date numeral and its own separate currency.
         * This classifies only an internal non-target UNKNOWN layout. It never
         * interprets, corrects or uses that numeral as a calendar day. */
        private int[] unknownNumericSlot(int slot,int knownTop,int knownBottom,int knownHeight,int height){
            NativeCalendarDateIntent.Rect cover=source.projection.completeCellPixelCover(slot);
            int numeric=-1,currency=-1;
            for(int i=0;i<readings.size();i++){
                Reading r=readings.get(i);
                if(!(r.left<cover.right&&r.right>cover.left&&r.top<cover.bottom&&r.bottom>cover.top))continue;
                // Entire original boxes must already belong to this one slot.
                if(slots[i]!=slot)return null;
                if(r.text.matches("[3-9][0-9]")&&Integer.parseInt(r.text)>31){
                    if(numeric>=0)return null;numeric=i;
                }else if(r.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")){
                    if(currency>=0)return null;currency=i;
                }else return null;
            }
            if(numeric<0||currency<0)return null;
            Reading glyph=readings.get(numeric),price=readings.get(currency);
            int glyphHeight=glyph.bottom-glyph.top;
            if(glyphHeight*4L<height||glyphHeight*2L>height
                    ||price.bottom-price.top>height/3||price.top<glyph.bottom)return null;
            // The currency does not take part in the date-band comparison.
            int bandTop=Math.max(knownTop,glyph.top),bandBottom=Math.min(knownBottom,glyph.bottom);
            if(knownHeight*4L<height||2L*(bandBottom-bandTop)<Math.max(knownHeight,glyphHeight))return null;
            return new int[]{numeric,currency};
        }
        /** Compare only original readings and model claims. No inferred weekday
         * origin or date value is inserted into the model's raw transcript. */
        Map<String,Object> requireConsistent(NativeCalendarDateIntent intent){
            need(intent!=null&&intent.modelVisibleDays!=null&&intent.modelTargetIndex!=null
                    &&source.facts.observationId.equals(intent.observationId)&&source.goal.contractSha256.equals(intent.goalSha256)
                    &&source.pngSha256.equals(intent.pngSha256)&&source.projection.projectionSha256.equals(intent.projectionSha256),
                    "model transcript must retain the same original calendar source");
            int expected=source.projection.transcribedTargetIndex(intent.modelVisibleDays,source.goal.departureDate.getDayOfMonth());
            need(expected==intent.modelTargetIndex.intValue(),"model target slot changed after strict transcription parsing");
            int target=source.goal.departureDate.getDayOfMonth(),targetCount=0,targetSource=-1;
            for(int i=0;i<readings.size();i++){
                String text=readings.get(i).text;
                // Exact original pure integer only: no trim, OCR correction,
                // prefix extraction, score threshold, price or festival parsing.
                if(!text.matches("[1-9]|[12][0-9]|3[01]"))continue;
                int day=Integer.parseInt(text),slot=slots[i];
                if(day==target){
                    targetCount++;targetSource=i;
                    need(slot==expected,"original OCR target position conflicts with model target slot");
                }
                if(slot==expected)
                    need(day==target,"original OCR numeric reading conflicts with model target slot");
            }
            need(targetCount==1,"one complete uniquely assigned original OCR target reading required; missing is not proof");
            Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("schema","hepta.native-calendar-ocr-grid-veto.v1");
            e.put("original_ocr",evidence());e.put("model_visible_days_sha256",NativeAppEvidence.hash(intent.modelVisibleDays));
            e.put("target_slot_index",expected);e.put("original_target_source_index",targetSource);
            e.put("nonzero_slot_spacing_consistent",true);e.put("unique_original_ocr_target_same_slot",true);
            e.put("numeric_conflict_scope","model_target_slot_only");
            e.put("model_raw_rewritten",false);e.put("missing_values_filled",false);e.put("weekday_origin_inferred",false);
            e.put("date_selection_verified",false);e.put("grants_dispatch_authority",false);
            return NativeAppEvidence.immutableMap(e);
        }
        /** Date-selection pixels only. A lower price band is excluded only
         * after this exact original grid supplies a complete, separated layout.
         * Unreadable or unfamiliar rows retain their entire original height.
         * The target retains its whole outward-rounded cell, including price,
         * background and any selected/disabled indication or overlay. */
        DatePixelBands datePixelBands(NativeCalendarDateProjection projection,NativeCalendarDateIntent intent){
            need(source.projection==projection,"same original projection and OCR grid required");
            requireConsistent(intent);
            List<NativeCalendarDateIntent.Rect> cells=projection.modelCellCandidates();
            String[] values=intent.modelVisibleDays.replace(';',',').split(",",-1);
            need(values.length==cells.size(),"complete unchanged model date grid required");
            int[] days=new int[values.length];
            for(int i=0;i<days.length;i++)days[i]=Integer.parseInt(values[i]);
            int width=source.modelImage().width;
            List<NativeCalendarDateIntent.Rect> regions=new ArrayList<NativeCalendarDateIntent.Rect>();
            List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();
            NativeCalendarDateIntent.Rect title=new NativeCalendarDateIntent.Rect(0,0,width,cells.get(0).top);
            regions.add(title);
            for(int row=0;row<cells.size()/7;row++){
                NativeCalendarDateIntent.Rect first=cells.get(row*7);
                int cut=separatedPriceBandTop(row,days,cells);
                NativeCalendarDateIntent.Rect band=new NativeCalendarDateIntent.Rect(0,first.top,width,cut);
                regions.add(band);
                Map<String,Object> evidence=new LinkedHashMap<String,Object>();
                evidence.put("row_index",row);evidence.put("date_state_bounds",band.evidence());
                evidence.put("complete_row_retained",cut==first.bottom);
                evidence.put("separated_lower_price_band",cut<first.bottom);
                evidence.put("date_values_filled",false);rows.add(NativeAppEvidence.immutableMap(evidence));
            }
            // Inner action coordinates cannot stand in for the full cell: the
            // outward cover includes fractional column edges and the full row.
            NativeCalendarDateIntent.Rect target=projection.completeCellPixelCover(intent.modelTargetIndex.intValue());
            regions.add(target);
            Map<String,Object> evidence=new LinkedHashMap<String,Object>();
            evidence.put("schema","hepta.native-calendar-original-date-pixel-regions.v1");
            evidence.put("original_ocr",evidence());evidence.put("projection_sha256",projection.projectionSha256);
            evidence.put("model_visible_days_sha256",NativeAppEvidence.hash(intent.modelVisibleDays));
            evidence.put("month_title_and_pregrid_bounds",title.evidence());evidence.put("rows",rows);
            evidence.put("target_slot_index",intent.modelTargetIndex);evidence.put("complete_target_cell_bounds",target.evidence());
            evidence.put("comparison_policy","exact_ARGB_all_title_pixels_whole_width_date_state_bands_and_complete_target_cell");
            evidence.put("unsupported_price_layout_keeps_complete_row",true);
            evidence.put("selected_and_disabled_glyph_colors_and_date_band_background_compared",true);
            evidence.put("lower_price_band_proves_date_or_fare",false);evidence.put("grants_dispatch_authority",false);
            return new DatePixelBands(projection,intent,regions,evidence);
        }
        /** Return the full row unless every nonzero model day has one original
         * same-cell large numeral and all price boxes form a smaller lower
         * band. No OCR reading is corrected or used to supply a missing day. */
        private int separatedPriceBandTop(int row,int[] days,List<NativeCalendarDateIntent.Rect> cells){
            NativeCalendarDateIntent.Rect first=cells.get(row*7);
            int top=first.top,bottom=first.bottom,height=bottom-top,cut=bottom;
            int[] dayCount=new int[7],priceCount=new int[7];
            int anchors=0,prices=0,maxDayBottom=top,minDayTop=bottom,maxDayTop=top,
                    minDayBottom=bottom,maxNonPriceBottom=top,maxPriceTop=top;
            for(int i=0;i<readings.size();i++){
                Reading reading=readings.get(i);int slot=slots[i];
                if(reading.bottom<=top||reading.top>=bottom)continue;
                // A box that crosses a row/column cannot justify excluding any
                // of that row's pixels, even when it happens to look like a price.
                if(slot<row*7||slot>=row*7+7)return bottom;
                int column=slot%7;
                if(reading.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")){
                    if(days[slot]<=0||++priceCount[column]!=1
                            ||reading.bottom-reading.top>height/3)return bottom;
                    prices++;cut=Math.min(cut,reading.top);maxPriceTop=Math.max(maxPriceTop,reading.top);
                }else{
                    maxNonPriceBottom=Math.max(maxNonPriceBottom,reading.bottom);
                    if(reading.text.matches("[1-9]|[12][0-9]|3[01]")){
                        if(Integer.parseInt(reading.text)!=days[slot]||++dayCount[column]!=1
                                ||(reading.bottom-reading.top)*4<height
                                ||(reading.bottom-reading.top)*2>height)return bottom;
                        anchors++;maxDayBottom=Math.max(maxDayBottom,reading.bottom);
                        minDayBottom=Math.min(minDayBottom,reading.bottom);
                        minDayTop=Math.min(minDayTop,reading.top);maxDayTop=Math.max(maxDayTop,reading.top);
                    }
                }
            }
            if(prices==0||anchors<2)return bottom;
            for(int column=0;column<7;column++)
                if(days[row*7+column]>0&&dayCount[column]!=1)return bottom;
            // The divider is an actual original price-box top, not a fixed
            // screen coordinate. The whole upper two thirds is a floor only;
            // every original non-price box must also fit above the divider.
            // Bounds are half-open: a date bottom equal to a price top
            // contains no shared pixel and is a valid observed separator.
            if((long)(cut-top)*3L<(long)height*2L||cut>=bottom
                    ||cut<maxDayBottom||cut<maxNonPriceBottom
                    ||maxDayTop-minDayTop>Math.max(1,height/16)
                    ||maxDayBottom-minDayBottom>Math.max(1,height/16)
                    ||maxPriceTop-cut>Math.max(1,height/12))return bottom;
            return cut;
        }
        Map<String,Object> evidence(){
            Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("schema","hepta.native-calendar-original-ocr-grid.v1");
            e.put("task_id",source.facts.taskId);e.put("owner_sha256",source.facts.ownerSha);
            e.put("observation_id",source.facts.observationId);e.put("model_image_sha256",source.projection.modelPngSha256);
            e.put("projection_sha256",source.projection.projectionSha256);e.put("validated_snapshot_sha256",snapshotSha256);
            e.put("validated_snapshot_bytes",snapshotBytes);e.put("snapshot_hash_is_archived_file_hash",false);
            e.put("original_box_count",readings.size());e.put("original_task_deadline_elapsed_ms",originalTaskDeadline);
            e.put("readings_remain_untrusted",true);e.put("grants_dispatch_authority",false);return NativeAppEvidence.immutableMap(e);
        }
        private static long integer(Object value){
            need(value instanceof Integer||value instanceof Long||value instanceof Short||value instanceof Byte,
                    "original integer OCR bounds and clocks required");return ((Number)value).longValue();
        }
    }
    /** Immutable OCR candidate, not a VLM receipt, selected date or input permit. */
    static final class DateCandidate {
        private final Grid grid;private final NativeCalendarDateEnvelope source;
        final int targetIndex,targetReadingIndex,day;
        private final int targetPriceReadingIndex;
        private final NativeCalendarDateProjection.OcrDatePriceSeparation pixelSeparation;
        private final Map<String,Object> value;
        private DateCandidate(Grid grid,NativeCalendarDateEnvelope source,int index,int reading,int day,
                int[] observedDays,int[] sourceIndexes,int[] unknownNumeric,int priceReading,
                NativeCalendarDateProjection.OcrDatePriceSeparation pixelSeparation){
            this.grid=grid;this.source=source;targetIndex=index;targetReadingIndex=reading;this.day=day;
            targetPriceReadingIndex=priceReading;this.pixelSeparation=pixelSeparation;
            List<Map<String,Object>> observed=new ArrayList<Map<String,Object>>();
            for(int i=0;i<observedDays.length;i++)if(observedDays[i]!=0){
                Map<String,Object> r=new LinkedHashMap<String,Object>();
                r.put("slot_index",i);r.put("original_reading_index",sourceIndexes[i]);
                r.put("original_text",grid.readings.get(sourceIndexes[i]).text);observed.add(NativeAppEvidence.immutableMap(r));
            }
            Reading original=grid.readings.get(reading);
            Map<String,Object> e=new LinkedHashMap<String,Object>();
            int row=index/7,unreadSlot=-1;
            for(int column=0;column<7;column++)if(observedDays[row*7+column]==0)unreadSlot=row*7+column;
            e.put("schema",pixelSeparation!=null?"hepta.native-calendar-original-ocr-candidate.v4"
                    :unknownNumeric!=null?"hepta.native-calendar-original-ocr-candidate.v3"
                    :unreadSlot<0?"hepta.native-calendar-original-ocr-candidate.v1"
                    :"hepta.native-calendar-original-ocr-candidate.v2");
            e.put("source_kind","original_local_ocr");e.put("original_ocr",grid.evidence());
            e.put("goal_sha256",source.goal.contractSha256);e.put("requested_date",source.goal.departureDate.toString());
            e.put("observed_month",source.observedMonth.toString());e.put("target_slot_index",index);
            e.put("original_target_reading_index",reading);e.put("original_target_text",original.text);
            e.put("original_target_bounds",java.util.Arrays.asList(original.left,original.top,original.right,original.bottom));
            e.put("directly_observed_numeric_readings",Collections.unmodifiableList(observed));
            e.put("target_row_all_seven_dates_directly_observed",unreadSlot<0);
            if(unreadSlot>=0){
                e.put("target_row_direct_numeric_count",6);
                e.put("unread_internal_non_target_slot_index",unreadSlot);
                e.put("unread_slot_value",observedDays[unreadSlot]);
                e.put("unread_slot_has_no_intersecting_original_ocr_box",unknownNumeric==null);
                e.put("unread_slot_has_two_directly_observed_neighbors",true);
                if(unknownNumeric==null)e.put("each_retained_date_box_has_large_numeral_scale",true);
                else{
                    Reading glyph=grid.readings.get(unknownNumeric[0]),currency=grid.readings.get(unknownNumeric[1]);
                    e.put("original_non_date_numeric_reading_index",unknownNumeric[0]);
                    e.put("original_non_date_numeric_text",glyph.text);
                    e.put("original_non_date_numeric_score_decimal",Double.toString(glyph.score));
                    e.put("original_non_date_numeric_bounds",java.util.Arrays.asList(glyph.left,glyph.top,glyph.right,glyph.bottom));
                    e.put("original_unknown_slot_currency_reading_index",unknownNumeric[1]);
                    e.put("original_unknown_slot_currency_text",currency.text);
                    e.put("original_unknown_slot_currency_score_decimal",Double.toString(currency.score));
                    e.put("original_unknown_slot_currency_bounds",java.util.Arrays.asList(currency.left,currency.top,currency.right,currency.bottom));
                    e.put("original_target_score_decimal",Double.toString(original.score));
                    e.put("non_date_numeric_text_repaired",false);
                    e.put("unknown_slot_date_inferred",false);
                    e.put("currency_used_in_date_band",false);
                    e.put("all_known_dates_and_unknown_glyph_share_vertical_band",true);
                    e.put("actual_target_and_unknown_neighbors_have_large_numeral_scale",true);
                }
            }
            e.put("target_own_date_and_currency_are_separated",true);
            if(pixelSeparation!=null){
                Reading price=grid.readings.get(priceReading);
                pixelSeparation.requireFor(source.projection,index,
                        new NativeCalendarDateIntent.Rect(original.left,original.top,original.right,original.bottom),
                        new NativeCalendarDateIntent.Rect(price.left,price.top,price.right,price.bottom));
                e.put("date_price_separation_basis","same_original_pixels_uniform_edge_and_full_height_side_margins");
                e.put("original_target_score_decimal",Double.toString(original.score));
                e.put("original_target_price_reading_index",priceReading);e.put("original_target_price_text",price.text);
                e.put("original_target_price_score_decimal",Double.toString(price.score));
                e.put("original_target_price_bounds",java.util.Arrays.asList(price.left,price.top,price.right,price.bottom));
                e.put("original_ocr_boxes_overlap",true);e.put("original_ocr_boxes_rewritten",false);
                e.put("date_price_pixel_separation",pixelSeparation.evidence());
                e.put("score_is_correctness_proof",false);
            }
            e.put("missing_dates_filled",false);e.put("weekday_origin_inferred",false);
            e.put("model_transcript_created",false);e.put("ocr_is_date_correctness_proof",false);
            e.put("date_selection_verified",false);e.put("grants_dispatch_authority",false);
            value=NativeAppEvidence.immutableMap(e);
        }
        void requireFor(NativeCalendarDateEnvelope expected,Grid actual){
            need(source==expected&&grid==actual&&actual!=null&&actual.source==expected
                    &&day==expected.goal.departureDate.getDayOfMonth()
                    &&targetIndex==actual.slots[targetReadingIndex]
                    &&Integer.toString(day).equals(actual.readings.get(targetReadingIndex).text),
                    "same immutable original OCR candidate/source/grid required");
            if(pixelSeparation!=null){
                need(targetPriceReadingIndex>=0&&targetPriceReadingIndex<actual.readings.size()
                        &&actual.slots[targetPriceReadingIndex]==targetIndex,"same original target price reading required");
                Reading date=actual.readings.get(targetReadingIndex),price=actual.readings.get(targetPriceReadingIndex);
                pixelSeparation.requireFor(expected.projection,targetIndex,
                        new NativeCalendarDateIntent.Rect(date.left,date.top,date.right,date.bottom),
                        new NativeCalendarDateIntent.Rect(price.left,price.top,price.right,price.bottom));
            }
        }
        void requireFor(NativeCalendarDateEnvelope expected){requireFor(expected,grid);}
        Map<String,Object> evidence(){return value;}
    }
    /** An immutable comparison description bound to the exact in-memory
     * original projection and parsed model intent. It is not an input permit. */
    static final class DatePixelBands {
        private final NativeCalendarDateProjection projection;
        private final NativeCalendarDateIntent intent;
        final List<NativeCalendarDateIntent.Rect> regions;
        final Map<String,Object> evidence;
        final long regionPixelCount;
        private DatePixelBands(NativeCalendarDateProjection projection,NativeCalendarDateIntent intent,
                List<NativeCalendarDateIntent.Rect> regions,Map<String,Object> evidence){
            this.projection=projection;this.intent=intent;
            this.regions=Collections.unmodifiableList(new ArrayList<NativeCalendarDateIntent.Rect>(regions));
            this.evidence=NativeAppEvidence.immutableMap(evidence);long count=0;
            for(NativeCalendarDateIntent.Rect region:regions)
                count=Math.addExact(count,(long)(region.right-region.left)*(region.bottom-region.top));
            regionPixelCount=count;
        }
        void requireFor(NativeCalendarDateProjection expected,NativeCalendarDateIntent actual){
            need(projection==expected&&intent==actual,"original date pixel projection and model intent changed");
        }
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
