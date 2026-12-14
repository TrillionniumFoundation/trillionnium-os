package org.trillionnium.hepta.local;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Separate model proposal. No ActionDecision, platform input or successful date
 * receipt can be constructed from this object. A rectangle is an unverified local
 * visual grounding claim, not an observed AX day cell.
 */
final class NativeCalendarDateIntent {
    static final String SCHEMA="hepta.native-calendar-select-date.v3",ACTION="calendar.select_date";
    static final String GRID_ACTION="calendar.read_days",GRID_SCHEMA="hepta.native-calendar-grid-read.v1";
    static final String COMPACT_GRID_ACTION="calendar.read_days.v2",COMPACT_GRID_SCHEMA="hepta.native-calendar-grid-read.v2";
    private static final Set<String> COMPACT_GRID_KEYS=Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(
            "action","observation_id","visible_days")));
    private static final Set<String> GRID_KEYS=Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(
            "reason","action","observation_id","package","goal_sha256","screen_sha256","visible_days")));
    private static final Set<String> KEYS=Collections.unmodifiableSet(new TreeSet<String>(Arrays.asList(
            "reason","action","observation_id","package","goal_sha256","date","screen_sha256","left","top","right","bottom")));
    final String reason,observationId,packageName,goalSha256,date,pngSha256;
    final Rect cell,modelCell;
    final String projectionSha256,modelVisibleDays,modelAction;
    final Integer modelTargetIndex;
    final NativeCalendarOcrEvidence.DateCandidate originalOcrCandidate;
    private NativeCalendarDateIntent(Map<String,Object> f,Rect cell,Rect modelCell,String projectionSha256,
            String visibleDays,Integer targetIndex){
        this(f,cell,modelCell,projectionSha256,visibleDays,targetIndex,null);
    }
    private NativeCalendarDateIntent(Map<String,Object> f,Rect cell,Rect modelCell,String projectionSha256,
            String visibleDays,Integer targetIndex,NativeCalendarOcrEvidence.DateCandidate ocrCandidate){
        originalOcrCandidate=ocrCandidate;
        reason=(String)f.get("reason");observationId=(String)f.get("observation_id");packageName=(String)f.get("package");
        goalSha256=(String)f.get("goal_sha256");date=(String)f.get("date");pngSha256=(String)f.get("screen_sha256");this.cell=cell;this.modelCell=modelCell;this.projectionSha256=projectionSha256;
        modelVisibleDays=visibleDays;modelTargetIndex=targetIndex;modelAction=(String)f.get("action");
    }
    static NativeCalendarDateIntent parse(String raw,NativeCalendarDateEnvelope expected)throws ActionDecision.InvalidActionException{
        Map<String,Object> f=ActionDecision.strictFields(raw);
        if(expected!=null&&expected.projection!=null)return parseGrid(f,expected);
        need(expected!=null&&f.keySet().equals(KEYS),"exact calendar select-date fields required");
        for(String k:Arrays.asList("reason","action","observation_id","package","goal_sha256","date","screen_sha256"))
            need(f.get(k) instanceof String,"calendar string type differs: "+k);
        for(String k:Arrays.asList("left","top","right","bottom"))need(f.get(k) instanceof Integer,"calendar pixel coordinates must be canonical integers");
        String why=(String)f.get("reason");need(!why.isEmpty()&&why.codePointCount(0,why.length())<=96,"reason must contain 1..96 Unicode code points");
        need(ACTION.equals(f.get("action"))&&expected.facts.observationId.equals(f.get("observation_id"))
                &&NativeAppGoal.CTRIP_PACKAGE.equals(f.get("package"))&&expected.goal.contractSha256.equals(f.get("goal_sha256"))
                &&expected.goal.departureDate.toString().equals(f.get("date"))&&expected.pngSha256.equals(f.get("screen_sha256")),
                "intent is not bound to the original goal and pixel observation");
        Rect modelCell,cell;
        try{
            modelCell=new Rect((Integer)f.get("left"),(Integer)f.get("top"),(Integer)f.get("right"),(Integer)f.get("bottom"));
            cell=expected.projection==null?modelCell:expected.projection.toScreen(modelCell);
        }catch(IllegalArgumentException invalid){throw new ActionDecision.InvalidActionException(invalid.getMessage());}
        need(expected.monthRegion.contains(cell),"one cell rectangle must be entirely within the actually observed target-month region");
        need((long)(cell.right-cell.left)*7<=expected.monthRegion.right-expected.monthRegion.left,
                "whole-month and whole-row rectangles are not one date cell");
        return new NativeCalendarDateIntent(f,cell,modelCell,null,null,null);
    }
    /** The image model transcribes all observed slots without seeing the
     * private requested day. No model-supplied rectangle or forced date echo
     * selects the first grammar alternative. The transcribed day remains an
     * untrusted image claim; only a later actual FORM can verify selection. */
    private static NativeCalendarDateIntent parseGrid(Map<String,Object> f,NativeCalendarDateEnvelope expected)
            throws ActionDecision.InvalidActionException{
        boolean compact=COMPACT_GRID_ACTION.equals(f.get("action"));
        Set<String> keys=compact?COMPACT_GRID_KEYS:GRID_KEYS;
        need(f.keySet().equals(keys),"exact calendar visible-day transcription fields required");
        for(String k:keys)need(f.get(k) instanceof String,"calendar grid string type differs: "+k);
        if(compact){
            need(expected.facts.observationId.equals(f.get("observation_id")),
                    "compact transcription is not bound to the original pixel observation");
        }else{
            String why=(String)f.get("reason");
            need(!why.isEmpty()&&why.codePointCount(0,why.length())<=96,"reason must contain 1..96 Unicode code points");
            need(GRID_ACTION.equals(f.get("action"))&&expected.facts.observationId.equals(f.get("observation_id"))
                    &&NativeAppGoal.CTRIP_PACKAGE.equals(f.get("package"))
                    &&expected.goal.contractSha256.equals(f.get("goal_sha256"))
                    &&expected.pngSha256.equals(f.get("screen_sha256")),
                    "visible-day transcription is not bound to the original goal and pixel observation");
        }
        String days=(String)f.get("visible_days");int index;Rect modelCell,cell;
        try{
            index=expected.projection.transcribedTargetIndex(days,expected.goal.departureDate.getDayOfMonth());
            modelCell=expected.projection.modelCellCandidates().get(index);
            cell=expected.projection.toScreen(modelCell);
        }catch(IllegalArgumentException invalid){throw new ActionDecision.InvalidActionException(invalid.getMessage());}
        need(expected.monthRegion.contains(cell),"transcribed target slot left the actually observed month region");
        Map<String,Object> privateFields=new LinkedHashMap<String,Object>(f);
        if(compact){
            // Context is retained by the original Offer and opaque Adapter
            // receipt; these fields were NOT generated by the model. Raw text
            // is never completed, repaired or rewritten by this parser.
            privateFields.put("package",NativeAppGoal.CTRIP_PACKAGE);
            privateFields.put("goal_sha256",expected.goal.contractSha256);
            privateFields.put("screen_sha256",expected.pngSha256);
        }
        privateFields.put("date",expected.goal.departureDate.toString());
        return new NativeCalendarDateIntent(privateFields,cell,modelCell,expected.projection.projectionSha256,days,Integer.valueOf(index));
    }
    static NativeCalendarDateIntent fromOriginalOcr(NativeCalendarDateEnvelope source,
            NativeCalendarOcrEvidence.DateCandidate candidate)throws ActionDecision.InvalidActionException{
        need(source!=null&&source.projection!=null&&candidate!=null,"typed original OCR source/candidate required");
        candidate.requireFor(source);
        Rect crop=source.projection.modelCellCandidates().get(candidate.targetIndex);
        Rect screen=source.projection.toScreen(crop);
        need(source.monthRegion.contains(screen),"original OCR slot left the actually observed month");
        Map<String,Object> f=new LinkedHashMap<String,Object>();f.put("reason","本地OCR原始日期框候选");
        f.put("observation_id",source.facts.observationId);f.put("package",source.facts.packageName);
        f.put("goal_sha256",source.goal.contractSha256);f.put("date",source.goal.departureDate.toString());
        f.put("screen_sha256",source.pngSha256);f.put("action",ACTION);
        return new NativeCalendarDateIntent(f,screen,crop,source.projection.projectionSha256,null,null,candidate);
    }
    Map<String,Object> evidence(){
        if(originalOcrCandidate!=null){
            Map<String,Object> e=new LinkedHashMap<String,Object>();
            e.put("schema","hepta.native-calendar-ocr-date-intent.v1");e.put("action",ACTION);
            e.put("source_kind","original_local_ocr");e.put("observation_id",observationId);
            e.put("package",packageName);e.put("goal_sha256",goalSha256);e.put("date",date);
            e.put("screen_sha256",pngSha256);e.put("cell",cell.evidence());e.put("crop_cell",modelCell.evidence());
            e.put("projection_sha256",projectionSha256);e.put("original_candidate",originalOcrCandidate.evidence());
            e.put("model_issued",false);e.put("ocr_is_date_correctness_proof",false);
            e.put("date_selection_verified",false);e.put("grants_dispatch_authority",false);
            return NativeAppEvidence.immutableMap(e);
        }
        Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("schema",SCHEMA);e.put("action",ACTION);
        e.put("observation_id",observationId);e.put("package",packageName);e.put("goal_sha256",goalSha256);e.put("date",date);
        e.put("screen_sha256",pngSha256);e.put("cell",cell.evidence());e.put("reason",reason);
        e.put("model_cell",modelCell.evidence());e.put("coordinate_space","model_image_pixels");
        e.put("model_projection_sha256",projectionSha256);e.put("observed_week_row_and_column_verified",projectionSha256!=null);
        if(modelVisibleDays!=null){
            e.put("model_action",modelAction);e.put("model_visible_days",modelVisibleDays);
            e.put("model_generated_fields",new java.util.ArrayList<String>(COMPACT_GRID_ACTION.equals(modelAction)?COMPACT_GRID_KEYS:GRID_KEYS));
            e.put("immutable_context_from_original_offer",COMPACT_GRID_ACTION.equals(modelAction));
            e.put("raw_model_output_rewritten",false);
            e.put("model_target_candidate_index",modelTargetIndex);e.put("target_date_from_private_goal",true);
            e.put("visible_day_semantics_independently_verified",false);
        }
        e.put("cell_is_model_grounding_claim",true);e.put("grants_dispatch_authority",false);return NativeAppEvidence.immutableMap(e);}
    static final class Rect {
        final int left,top,right,bottom;
        Rect(int l,int t,int r,int b){if(l<0||t<0||r<=l||b<=t||r>8192||b>8192)
            throw new IllegalArgumentException("one nonempty bounded integer pixel rectangle required");left=l;top=t;right=r;bottom=b;}
        boolean contains(Rect r){return r!=null&&r.left>=left&&r.top>=top&&r.right<=right&&r.bottom<=bottom;}
        boolean same(Rect r){return r!=null&&left==r.left&&top==r.top&&right==r.right&&bottom==r.bottom;}
        Map<String,Object> evidence(){Map<String,Object> m=new LinkedHashMap<String,Object>();m.put("left",left);m.put("top",top);m.put("right",right);m.put("bottom",bottom);return Collections.unmodifiableMap(m);}
    }
    private static void need(boolean ok,String why)throws ActionDecision.InvalidActionException{if(!ok)throw new ActionDecision.InvalidActionException(why);}
}
