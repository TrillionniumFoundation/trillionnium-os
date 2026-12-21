package org.trillionnium.hepta.local;

import java.io.File;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lossless model input derived from one owned calendar observation. The original
 * full screenshot remains the authority-bearing frame. A crop, a pixel hash and
 * a model rectangle never supply window ownership or date-selection authority. */
final class NativeCalendarDateProjection {
    static final String SCHEMA="hepta.native-calendar-model-projection.v1";
    interface Codec {
        Pixels decode(byte[] png)throws Exception;
        byte[] encode(Pixels pixels)throws Exception;
    }
    static final class Pixels {
        final int width,height;
        private final int[] argb;
        Pixels(int width,int height,int[] pixels){
            need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=24000000L
                    &&pixels!=null&&pixels.length==(long)width*height,"complete bounded decoded pixels required");
            this.width=width;this.height=height;argb=pixels.clone();
            for(int pixel:argb)need((pixel>>>24)==255,"calendar projection requires opaque original pixels");
        }
        int[] copyArgb(){return argb.clone();}
        /** Exact whole-area comparison: no contrast threshold, center crop,
         * OCR absence, date arithmetic or inferred background color. */
        Integer uniformArgb(NativeCalendarDateIntent.Rect area){
            need(area!=null&&area.right<=width&&area.bottom<=height,"complete pixel area required");
            int color=argb[area.top*width+area.left];
            for(int y=area.top;y<area.bottom;y++)for(int x=area.left;x<area.right;x++)
                if(argb[y*width+x]!=color)return null;
            return Integer.valueOf(color);
        }
        /** The source already owns a private, bounded, opaque array. Only
         * this constructor can adopt the fresh crop array; no caller can
         * retain an alias or bypass the public decoded-pixel checks. */
        private Pixels(Pixels source,NativeCalendarDateIntent.Rect rect){
            need(rect!=null&&rect.right<=source.width&&rect.bottom<=source.height,"crop outside original decoded pixels");
            width=rect.right-rect.left;height=rect.bottom-rect.top;argb=new int[width*height];
            for(int y=0;y<height;y++)System.arraycopy(source.argb,(rect.top+y)*source.width+rect.left,argb,y*width,width);
        }
        Pixels crop(NativeCalendarDateIntent.Rect rect){return new Pixels(this,rect);}
        boolean same(Pixels other){return other!=null&&width==other.width&&height==other.height&&Arrays.equals(argb,other.argb);}
        boolean same(Pixels other,NativeCalendarDateIntent.Rect area){
            need(other!=null&&width==other.width&&height==other.height&&area!=null
                    &&area.right<=width&&area.bottom<=height,"same complete bounded pixel canvases required");
            for(int y=area.top;y<area.bottom;y++)for(int x=area.left;x<area.right;x++)
                if(argb[y*width+x]!=other.argb[y*width+x])return false;
            return true;
        }
        String sha256()throws Exception{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            byte[] row=new byte[width*4];
            for(int y=0;y<height;y++){
                for(int x=0;x<width;x++){
                    int value=argb[y*width+x],at=x*4;
                    row[at]=(byte)(value>>>24);row[at+1]=(byte)(value>>>16);
                    row[at+2]=(byte)(value>>>8);row[at+3]=(byte)value;
                }
                digest.update(row);
            }
            StringBuilder value=new StringBuilder(64);
            for(byte b:digest.digest())value.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            return value.toString();
        }
    }
    private static final class Geometry {
        final NativeCalendarDateIntent.Rect crop;
        final List<NativeAppEvidence.Node> rows;
        final Map<String,Object> evidence;
        Geometry(NativeCalendarDateEnvelope source){
            NativeAppEvidence.Frame facts=source.facts;NativeAppEvidence.Node list=null;
            for(NativeAppEvidence.Node n:facts.nodes)if("ctrip.android.view:id/calendar_list".equals(n.viewId)){
                need(list==null,"one observed calendar list required for projection");list=n;
            }
            need(list!=null&&facts.usable(list)&&list.path!=null,"original complete calendar list required");
            NativeCtripFlightPage.Page page=NativeCtripFlightPage.inspect(source.goal,facts);
            NativeAppEvidence.Node title=null;
            for(Map<String,Object> month:page.calendarMonths){
                if(Integer.valueOf(source.observedMonth.getYear()).equals(month.get("year"))
                        &&Integer.valueOf(source.observedMonth.getMonthValue()).equals(month.get("month"))){
                    need(title==null,"one observed target-month title required");title=facts.byId.get(month.get("node_id"));
                }
            }
            need(title!=null&&facts.usable(title)&&title.path!=null&&title.bottom<=source.monthRegion.top,
                    "actual month title must precede the target month");
            int top=title.top,slash=title.path.lastIndexOf('/');
            need(slash>0,"original month-title parent path required");
            String parentPath=title.path.substring(0,slash);
            for(NativeAppEvidence.Node n:facts.nodes)if(parentPath.equals(n.path)
                    &&title.within(n)&&n.top>=list.top&&n.bottom<=source.monthRegion.top
                    &&n.left>=source.monthRegion.left&&n.right<=source.monthRegion.right)
                top=Math.min(top,n.top);
            crop=new NativeCalendarDateIntent.Rect(source.monthRegion.left,top,source.monthRegion.right,source.monthRegion.bottom);
            need(crop.contains(rect(title))&&crop.contains(source.monthRegion),"crop must protect the complete title and month region");
            List<NativeAppEvidence.Node> weekRows=new ArrayList<NativeAppEvidence.Node>();
            String prefix=list.path+"/";
            for(NativeAppEvidence.Node n:facts.nodes){
                if(n.path==null||!n.path.startsWith(prefix)||n.path.substring(prefix.length()).indexOf('/')>=0
                        ||!source.monthRegion.contains(rectIfNonempty(n)))continue;
                need(facts.usable(n)&&"android.view.View".equals(n.className)&&"android.widget.ListView".equals(n.parentClass)
                        &&n.viewId.isEmpty()&&n.text.isEmpty()&&n.description.isEmpty()&&n.label.isEmpty()
                        &&n.enabled&&!n.editable&&!n.password&&!n.scrollable&&n.scrollDirections.isEmpty(),
                        "only observed plain week rows may define a calendar cell grid");
                for(NativeAppEvidence.Node child:facts.nodes)
                    need(child.path==null||!child.path.startsWith(n.path+"/"),"week row must be an actual observed leaf");
                need(n.right-n.left>=7,"week row cannot contain seven positive-width columns");weekRows.add(n);
            }
            need(!weekRows.isEmpty()&&weekRows.size()<=6,"one to six complete observed week rows required");
            Collections.sort(weekRows,new Comparator<NativeAppEvidence.Node>(){
                public int compare(NativeAppEvidence.Node a,NativeAppEvidence.Node b){return Integer.compare(a.top,b.top);}});
            NativeAppEvidence.Node first=weekRows.get(0),previous=null;
            List<Map<String,Object>> encoded=new ArrayList<Map<String,Object>>();
            for(NativeAppEvidence.Node row:weekRows){
                need(row.left==first.left&&row.right==first.right&&row.bottom-row.top==first.bottom-first.top
                        &&(previous==null||row.top>=previous.bottom),"observed week rows must have one consistent nonoverlapping grid");
                Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("node_id",row.id);
                value.put("native_tree_path",row.path);value.put("node_ref_signature",row.signature);
                value.put("screen_bounds",rect(row).evidence());
                value.put("model_bounds",translate(rect(row),-crop.left,-crop.top).evidence());encoded.add(value);previous=row;
            }
            rows=Collections.unmodifiableList(weekRows);
            Map<String,Object> value=new LinkedHashMap<String,Object>();
            value.put("source_rect",crop.evidence());value.put("month_region",source.monthRegion.evidence());
            value.put("month_title_node_id",title.id);value.put("month_title_bounds",rect(title).evidence());
            value.put("observed_week_rows",encoded);value.put("columns_per_week",7);
            value.put("columns_select_dates_without_model",false);value.put("day_cell_accessibility_labels_available",false);
            evidence=NativeAppEvidence.immutableMap(value);
        }
        NativeCalendarDateIntent.Rect toScreen(NativeCalendarDateIntent.Rect model){
            need(model!=null&&model.right<=crop.right-crop.left&&model.bottom<=crop.bottom-crop.top,
                    "model rectangle lies outside the exact crop");
            NativeCalendarDateIntent.Rect screen=translate(model,crop.left,crop.top);int matches=0;
            for(NativeAppEvidence.Node row:rows)if(rect(row).contains(screen)){
                long width=row.right-row.left;
                for(int column=0;column<7;column++)
                    if((long)(screen.left-row.left)*7>=column*width
                            &&(long)(screen.right-row.left)*7<=(column+1)*width)matches++;
            }
            need(matches==1,"one model rectangle must fit inside one observed week row and one day-width column");
            return screen;
        }
    }
    final LocalInference.CurrentFrame modelFrame;
    final NativeCalendarDateIntent.Rect sourceRect;
    final String modelPngSha256,protectedArgbSha256,projectionSha256;
    private final NativeCalendarDateEnvelope original;
    private final Geometry geometry;
    private final Codec codec;
    private final Pixels protectedPixels;
    private final File modelPath;
    private final Map<String,Object> evidence;
    private final List<Integer> uniformEmptySlots;
    private final List<Map<String,Object>> uniformEmptyEvidence;

    private NativeCalendarDateProjection(final NativeCalendarDateEnvelope original,Geometry geometry,Codec codec,
            Pixels pixels,File modelPath,String modelSha,int sourcePngBytes,int modelPngBytes)throws Exception{
        this.original=original;this.geometry=geometry;this.codec=codec;protectedPixels=pixels;
        this.modelPath=modelPath;sourceRect=geometry.crop;modelPngSha256=modelSha;protectedArgbSha256=pixels.sha256();
        List<Integer> emptySlots=new ArrayList<Integer>();
        List<Map<String,Object>> emptyEvidence=new ArrayList<Map<String,Object>>();
        for(int index=0;index<geometry.rows.size()*7;index++){
            NativeCalendarDateIntent.Rect cover=cellPixelCover(index);
            Integer color=pixels.uniformArgb(cover);
            if(color!=null){
                emptySlots.add(index);Map<String,Object> cell=new LinkedHashMap<String,Object>();
                cell.put("slot_index",index);cell.put("row_index",index/7);cell.put("column_index",index%7);
                cell.put("model_pixel_cover",cover.evidence());
                cell.put("pixel_count",(long)(cover.right-cover.left)*(cover.bottom-cover.top));
                cell.put("uniform_argb",String.format(java.util.Locale.ROOT,"%08x",color.intValue()));
                cell.put("all_covered_pixels_identical",true);emptyEvidence.add(NativeAppEvidence.immutableMap(cell));
            }
        }
        uniformEmptySlots=Collections.unmodifiableList(emptySlots);
        uniformEmptyEvidence=Collections.unmodifiableList(emptyEvidence);
        Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("schema",SCHEMA);
        value.put("observation_id",original.facts.observationId);value.put("source_screen_sha256",original.pngSha256);
        value.put("source_file_name",original.image.image.getName());value.put("source_png_bytes",sourcePngBytes);
        value.put("model_png_bytes",modelPngBytes);
        value.put("source_width",original.image.width);value.put("source_height",original.image.height);
        value.put("model_png_sha256",modelSha);value.put("model_width",pixels.width);value.put("model_height",pixels.height);
        value.put("model_file_name",modelPath.getName());value.put("geometry",geometry.evidence);
        value.put("protected_argb_sha256",protectedArgbSha256);value.put("protected_pixel_count",(long)pixels.width*pixels.height);
        value.put("pixel_encoding","ARGB8888_big_endian_row_major");value.put("model_coordinate_space","crop_pixels");
        value.put("screen_x_equals_model_x_plus",sourceRect.left);value.put("screen_y_equals_model_y_plus",sourceRect.top);
        value.put("scale_numerator",1);value.put("scale_denominator",1);value.put("rotation_applied",false);
        value.put("lossless_roundtrip_pixels_verified",true);value.put("full_original_frame_retained",true);
        value.put("grants_dispatch_authority",false);value.put("model_cell_semantics_verified",false);
        value.put("uniform_empty_cells",uniformEmptyEvidence);
        value.put("uniform_empty_cell_policy","all_ARGB_pixels_full_row_height_outward_rounded_column_cover");
        value.put("uniform_empty_cells_identify_dates",false);
        evidence=NativeAppEvidence.immutableMap(value);projectionSha256=NativeAppEvidence.fingerprint(value);
        LocalInference.CurrentFrame full=original.image;
        modelFrame=new LocalInference.CurrentFrame(modelPath,full.taskId,full.ownerSha256,full.observationId,
                full.backgroundGeneration,full.packageName,modelSha,pixels.width,pixels.height,
                full.displayId,full.windowId,full.rotation,full.capturedElapsedMillis,full.taskOwnerEvidence(),
                new LocalInference.Currentness(){public void requireCurrent()throws Exception{
                    original.requireUnchangedOriginal();requireStoredModel();
                }});
    }
    static NativeCalendarDateProjection create(NativeCalendarDateEnvelope source,Codec codec)throws Exception{
        need(source!=null&&source.projection==null&&codec!=null,"one original unprojected calendar frame required");
        MobiMindPrivateFiles.Read raw=source.readUnchangedOriginal();Geometry geometry=new Geometry(source);
        Pixels full=codec.decode(raw.bytes);need(full.width==source.image.width&&full.height==source.image.height,"decoded full-frame geometry differs");
        Pixels cropped=full.crop(geometry.crop);byte[] png=codec.encode(cropped);
        need(png!=null&&png.length>0&&png.length<=8*1024*1024,"bounded encoded crop PNG required");
        int[] dimensions=UiVenusInputContract.png(png);
        need(dimensions[0]==cropped.width&&dimensions[1]==cropped.height&&cropped.same(codec.decode(png)),
                "model PNG must round-trip every original protected pixel without scaling");
        // Codec work has no effect authority. Check the held source path
        // and live owner before writing the derived file; the complete
        // original is read and hashed again below, before acceptance.
        raw.unchangedPath();source.image.requireCurrent();
        File file=new File(source.image.image.getCanonicalFile().getParentFile(),"native-calendar-model-"+source.facts.observationId+".png");
        MobiMindPrivateFiles.writeNew(file,png);
        NativeCalendarDateProjection result=new NativeCalendarDateProjection(source,geometry,codec,cropped,file,MobiMindContract.sha(png),raw.bytes.length,png.length);
        result.requireStoredModel();source.requireUnchangedOriginal();return result;
    }
    void requireStoredModel()throws Exception{
        need(modelPath.equals(modelPath.getCanonicalFile()),"projected model path changed");
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(modelPath,8*1024*1024,true);
        need(modelPngSha256.equals(MobiMindContract.sha(read.bytes)),"sealed model crop bytes changed");read.unchangedPath();
    }
    NativeCalendarDateIntent.Rect toScreen(NativeCalendarDateIntent.Rect model){return geometry.toScreen(model);}
    Map<String,Object> evidence(){Map<String,Object> copy=new LinkedHashMap<String,Object>(evidence);
        copy.put("projection_sha256",projectionSha256);return NativeAppEvidence.immutableMap(copy);}
    Map<String,Object> requireFreshPixels(NativeCalendarDateEnvelope current)throws Exception{
        return requireFreshPixels(current,null,null);
    }
    Map<String,Object> requireFreshPixels(NativeCalendarDateEnvelope current,
            NativeCalendarOcrEvidence.Grid originalOcr,NativeCalendarDateIntent intent)throws Exception{
        need(current!=null&&current.projection==null,"fresh original full-frame capture required");
        Geometry freshGeometry=new Geometry(current);
        need(geometry.evidence.equals(freshGeometry.evidence),"fresh observed month title and week-row geometry changed");
        current.requireUnchangedOriginal();MobiMindPrivateFiles.Read raw=MobiMindPrivateFiles.read(current.image.image,8*1024*1024,true);
        need(current.pngSha256.equals(MobiMindContract.sha(raw.bytes)),"fresh original PNG bytes differ");
        Pixels decoded=codec.decode(raw.bytes);
        need(decoded.width==current.image.width&&decoded.height==current.image.height,"fresh decoded full-frame geometry differs");
        Pixels fresh=decoded.crop(sourceRect);
        NativeCalendarOcrEvidence.DatePixelBands semantic=compareDatePixels(fresh,originalOcr,intent);
        boolean wholeMonthIdentical=semantic==null;
        String freshSha=fresh.sha256();raw.unchangedPath();current.requireUnchangedOriginal();requireStoredModel();
        Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("schema",wholeMonthIdentical
                ?"hepta.native-calendar-protected-pixel-comparison.v1":"hepta.native-calendar-date-state-pixel-comparison.v2");
        value.put("projection_sha256",projectionSha256);value.put("source_screen_sha256",original.pngSha256);
        value.put("fresh_screen_sha256",current.pngSha256);value.put("source_rect",sourceRect.evidence());
        if(wholeMonthIdentical){
            value.put("source_protected_argb_sha256",protectedArgbSha256);value.put("fresh_protected_argb_sha256",freshSha);
        }else{
            // These hashes cover the archived whole crop, including pixels
            // outside the enumerated date-selection comparison regions.
            value.put("source_whole_month_argb_sha256",protectedArgbSha256);value.put("fresh_whole_month_argb_sha256",freshSha);
        }
        value.put("protected_pixel_count",wholeMonthIdentical?(long)fresh.width*fresh.height:semantic.regionPixelCount);
        value.put("all_protected_pixels_identical",true);
        value.put("month_title_and_complete_month_region_protected",wholeMonthIdentical);value.put("complete_tree_and_state_required",true);
        if(semantic!=null){
            value.put("protected_pixel_count_includes_region_overlap",true);
            value.put("original_date_state_regions",semantic.evidence);
            value.put("month_title_and_all_observed_date_state_bands_protected",true);
            value.put("complete_model_target_cell_protected",true);
            value.put("source_and_fresh_whole_month_pixels_identical",false);
            value.put("lower_price_or_non_date_pixels_are_date_authority",false);
            value.put("calendar_hint_price_is_business_result",false);
        }
        value.put("full_screenshot_bytes_identical",original.pngSha256.equals(current.pngSha256));
        value.put("outside_region_pixels_grant_authority",false);value.put("pixel_tolerance",0);
        value.put("grants_dispatch_authority",false);return NativeAppEvidence.immutableMap(value);
    }
    /** Pure exact-pixel comparison only. The enclosing production method owns
     * all current capture, whole-file, owner and geometry checks. */
    private NativeCalendarOcrEvidence.DatePixelBands compareDatePixels(Pixels fresh,
            NativeCalendarOcrEvidence.Grid originalOcr,NativeCalendarDateIntent intent){
        if(protectedPixels.same(fresh))return null;
        need(originalOcr!=null&&intent!=null,"fresh month-title and complete target-month pixels changed");
        NativeCalendarOcrEvidence.DatePixelBands semantic=originalOcr.datePixelBands(this,intent);
        semantic.requireFor(this,intent);
        for(NativeCalendarDateIntent.Rect region:semantic.regions)
            need(protectedPixels.same(fresh,region),"fresh month title, date/state band or complete target cell changed");
        return semantic;
    }
    /** Covers every integer pixel intersecting the full rational day column,
     * including both fractional edge strips and the complete observed row height.
     * Unlike the inner action rectangle, this cover cannot crop away an edge glyph. */
    private NativeCalendarDateIntent.Rect cellPixelCover(int index){
        need(index>=0&&index<geometry.rows.size()*7,"observed whole-cell index required");
        NativeAppEvidence.Node row=geometry.rows.get(index/7);int column=index%7;
        long width=(long)row.right-row.left;
        int left=Math.toIntExact((long)row.left-sourceRect.left+width*column/7L);
        int right=Math.toIntExact((long)row.left-sourceRect.left+(width*(column+1L)+6L)/7L);
        return new NativeCalendarDateIntent.Rect(left,row.top-sourceRect.top,right,row.bottom-sourceRect.top);
    }
    /** Exact original pixels may prove that overlapping OCR rectangle edges
     * contain only the same surrounding cell color. This never changes a box,
     * interprets a numeral, repairs OCR or supplies an input capability. */
    private static Integer uniformOcrBoundary(Pixels pixels,NativeCalendarDateIntent.Rect cell,
            NativeCalendarDateIntent.Rect date,NativeCalendarDateIntent.Rect price){
        if(pixels==null||cell==null||date==null||price==null
                ||cell.right>pixels.width||cell.bottom>pixels.height
                ||!cell.contains(date)||!cell.contains(price)
                ||date.top>=price.top||price.top>=date.bottom||date.bottom>=price.bottom)return null;
        int left=Math.min(date.left,price.left),right=Math.max(date.right,price.right);
        // Both full-height side margins must exist inside the original slot.
        // Do not crop down to the text intersection or infer a background color.
        if(left<=cell.left||right>=cell.right)return null;
        NativeCalendarDateIntent.Rect overlap=new NativeCalendarDateIntent.Rect(cell.left,price.top,cell.right,date.bottom);
        NativeCalendarDateIntent.Rect leftMargin=new NativeCalendarDateIntent.Rect(cell.left,date.top,left,price.bottom);
        NativeCalendarDateIntent.Rect rightMargin=new NativeCalendarDateIntent.Rect(right,date.top,cell.right,price.bottom);
        Integer color=pixels.uniformArgb(overlap);
        if(color==null||!color.equals(pixels.uniformArgb(leftMargin))||!color.equals(pixels.uniformArgb(rightMargin))
                ||pixels.uniformArgb(date)!=null||pixels.uniformArgb(price)!=null)return null;
        return color;
    }
    OcrDatePriceSeparation originalOcrDatePriceSeparation(int slot,NativeCalendarDateIntent.Rect date,
            NativeCalendarDateIntent.Rect price){
        List<NativeCalendarDateIntent.Rect> cells=modelCellCandidates();
        if(slot<0||slot>=cells.size())return null;
        NativeCalendarDateIntent.Rect cell=cells.get(slot);
        Integer color=uniformOcrBoundary(protectedPixels,cell,date,price);
        return color==null?null:new OcrDatePriceSeparation(this,slot,cell,date,price,color.intValue());
    }
    /** A private immutable data proof bound to this exact protected projection. */
    static final class OcrDatePriceSeparation {
        private final NativeCalendarDateProjection projection;
        private final int slot;
        private final NativeCalendarDateIntent.Rect date,price;
        private final Map<String,Object> value;
        private OcrDatePriceSeparation(NativeCalendarDateProjection p,int slot,NativeCalendarDateIntent.Rect cell,
                NativeCalendarDateIntent.Rect date,NativeCalendarDateIntent.Rect price,int color){
            projection=p;this.slot=slot;this.date=date;this.price=price;
            int left=Math.min(date.left,price.left),right=Math.max(date.right,price.right);
            NativeCalendarDateIntent.Rect overlap=new NativeCalendarDateIntent.Rect(cell.left,price.top,cell.right,date.bottom);
            NativeCalendarDateIntent.Rect leftMargin=new NativeCalendarDateIntent.Rect(cell.left,date.top,left,price.bottom);
            NativeCalendarDateIntent.Rect rightMargin=new NativeCalendarDateIntent.Rect(right,date.top,cell.right,price.bottom);
            Map<String,Object> e=new LinkedHashMap<String,Object>();
            e.put("schema","hepta.native-calendar-original-ocr-pixel-separation.v1");
            e.put("task_id",p.original.facts.taskId);e.put("owner_sha256",p.original.facts.ownerSha);
            e.put("observation_id",p.original.facts.observationId);e.put("background_generation",p.original.facts.generation);
            e.put("display_id",p.original.facts.displayId);e.put("window_id",p.original.facts.windowId);
            e.put("source_screen_sha256",p.original.pngSha256);e.put("model_image_sha256",p.modelPngSha256);
            e.put("model_image_width",p.protectedPixels.width);e.put("model_image_height",p.protectedPixels.height);
            e.put("projection_sha256",p.projectionSha256);e.put("protected_argb_sha256",p.protectedArgbSha256);
            e.put("source_rect",p.sourceRect.evidence());e.put("target_slot_index",slot);
            e.put("coordinate_space","crop_pixels");e.put("original_inner_cell",cell.evidence());
            e.put("original_date_box",date.evidence());e.put("original_price_box",price.evidence());
            e.put("whole_inner_width_overlap_band",overlap.evidence());
            e.put("whole_box_height_left_margin",leftMargin.evidence());e.put("whole_box_height_right_margin",rightMargin.evidence());
            e.put("uniform_argb",String.format(java.util.Locale.ROOT,"%08x",color));
            e.put("overlap_height",date.bottom-price.top);e.put("pixel_tolerance",0);
            e.put("all_separator_and_margin_pixels_identical",true);e.put("both_original_text_boxes_are_nonuniform",true);
            e.put("color_was_observed_not_preselected",true);e.put("original_ocr_boxes_rewritten",false);
            e.put("ocr_text_repaired",false);e.put("date_arithmetic_performed",false);
            e.put("model_transcript_created",false);e.put("date_selection_verified",false);e.put("grants_dispatch_authority",false);
            value=NativeAppEvidence.immutableMap(e);
        }
        void requireFor(NativeCalendarDateProjection expected,int target,NativeCalendarDateIntent.Rect actualDate,
                NativeCalendarDateIntent.Rect actualPrice){
            need(projection==expected&&slot==target&&actualDate!=null&&actualPrice!=null
                    &&date.evidence().equals(actualDate.evidence())&&price.evidence().equals(actualPrice.evidence()),
                    "same original projection, slot and unmodified OCR rectangles required");
        }
        Map<String,Object> evidence(){return value;}
    }
    NativeCalendarDateIntent.Rect completeCellPixelCover(int index){return cellPixelCover(index);}
    boolean uniformEmptySlot(int index){
        need(index>=0&&index<geometry.rows.size()*7,"observed whole-cell index required");
        return uniformEmptySlots.contains(index);
    }
    /** Geometry alternatives only. No date arithmetic, OCR result or day identity
     * is assigned here; the model must select a candidate from the actual crop. */
    List<NativeCalendarDateIntent.Rect> modelCellCandidates(){
        List<NativeCalendarDateIntent.Rect> values=new ArrayList<NativeCalendarDateIntent.Rect>();
        for(NativeAppEvidence.Node row:geometry.rows){
            long width=(long)row.right-row.left;
            for(int column=0;column<7;column++){
                // Integer pixels strictly inside the original rational column
                // boundaries; never round an edge into its adjacent day slot.
                int left=Math.toIntExact((long)row.left-sourceRect.left+(width*column+6L)/7L);
                int right=Math.toIntExact((long)row.left-sourceRect.left+width*(column+1L)/7L);
                NativeCalendarDateIntent.Rect cell=new NativeCalendarDateIntent.Rect(left,row.top-sourceRect.top,
                        right,row.bottom-sourceRect.top);
                geometry.toScreen(cell); // The unchanged one-row/one-column guard.
                values.add(cell);
            }
        }
        need(!values.isEmpty()&&values.size()<=42&&values.size()%7==0,"complete bounded observed candidate grid required");
        return Collections.unmodifiableList(values);
    }
    /** A bounded transcription task, not a list of preselected answers.
     * Row positions come only from observed nodes. The private requested day
     * and full-screen transform are deliberately absent from model input. */
    Map<String,Object> promptEvidence(){
        Map<String,Object> value=new LinkedHashMap<String,Object>();value.put("observed_month",original.observedMonth.toString());
        value.put("observation_id",original.facts.observationId);value.put("screen_sha256",original.pngSha256);
        value.put("original_screen_sha256",original.pngSha256);value.put("model_image_sha256",modelPngSha256);
        value.put("model_image_width",modelFrame.width);value.put("model_image_height",modelFrame.height);
        value.put("coordinate_space","crop_pixels");
        List<Map<String,Object>> rows=new ArrayList<Map<String,Object>>();
        for(NativeAppEvidence.Node row:geometry.rows){
            Map<String,Object> item=new LinkedHashMap<String,Object>();item.put("node_id",row.id);
            item.put("model_bounds",translate(rect(row),-sourceRect.left,-sourceRect.top).evidence());rows.add(item);
        }
        value.put("observed_week_rows",rows);value.put("transcription_rows",rows.size());
        value.put("columns_per_week",7);value.put("read_order","top_to_bottom_then_left_to_right");
        value.put("visible_days_format","seven comma-separated day numbers per row; semicolon between rows");
        value.put("zero_means_empty_or_unreadable",true);value.put("requested_day_disclosed",false);
        value.put("uniform_empty_cells",uniformEmptyEvidence);
        value.put("uniform_empty_cell_rule","only these complete single-color cells require 0; read all other cells from the image");
        value.put("uniform_empty_cells_identify_dates",false);
        value.put("projection_sha256",projectionSha256);value.put("day_coordinates_must_come_from_image",true);
        value.put("model_transcription_is_date_proof",false);
        return NativeAppEvidence.immutableMap(value);
    }
    int transcribedTargetIndex(String visibleDays,int requestedDay){
        need(visibleDays!=null&&visibleDays.length()>0&&visibleDays.length()<=125
                &&requestedDay>=1&&requestedDay<=31,"bounded original visible-day transcription required");
        String[] rows=visibleDays.split(";",-1);
        need(rows.length==geometry.rows.size(),"transcription must cover every actually observed week row");
        boolean[] seen=new boolean[32];int at=0,target=-1,previous=0,previousIndex=-1;
        for(String row:rows){
            String[] columns=row.split(",",-1);
            need(columns.length==7,"each observed week row requires exactly seven transcribed slots");
            for(String value:columns){
                need(value.matches("0|[1-9]|[12][0-9]|3[01]"),"day transcription must be canonical 0..31");
                int day=Integer.parseInt(value);
                need(!uniformEmptySlot(at)||day==0,"uniform whole-cell pixels require empty transcription");
                need(day<=original.observedMonth.lengthOfMonth(),"transcribed day does not belong to the observed month");
                if(day>0){
                    need(!seen[day]&&day>previous,"visible month day readings must be unique and ordered");
                    // A missing/unreadable slot remains 0. This is a veto only:
                    // it never fills a date or chooses a weekday origin.
                    need(previousIndex<0||day-previous==at-previousIndex,
                            "nonzero day spacing differs from the original slot spacing");
                    seen[day]=true;previous=day;previousIndex=at;
                    if(day==requestedDay){need(target<0,"requested day transcription is ambiguous");target=at;}
                }
                at++;
            }
        }
        need(at==modelCellCandidates().size()&&target>=0,
                "requested day must be read exactly once from the actual image; unknown is not a day");
        return target;
    }
    private static NativeCalendarDateIntent.Rect rect(NativeAppEvidence.Node n){return new NativeCalendarDateIntent.Rect(n.left,n.top,n.right,n.bottom);}
    private static NativeCalendarDateIntent.Rect rectIfNonempty(NativeAppEvidence.Node n){return n.right>n.left&&n.bottom>n.top&&n.left>=0&&n.top>=0?rect(n):null;}
    private static NativeCalendarDateIntent.Rect translate(NativeCalendarDateIntent.Rect r,int x,int y){
        return new NativeCalendarDateIntent.Rect(Math.addExact(r.left,x),Math.addExact(r.top,y),Math.addExact(r.right,x),Math.addExact(r.bottom,y));}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
