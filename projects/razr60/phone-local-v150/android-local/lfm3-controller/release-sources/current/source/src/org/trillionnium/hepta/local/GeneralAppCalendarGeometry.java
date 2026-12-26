package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Pure interpretation of literal General AX and original full-image OCR.
 * The result is data only. No constructor here owns a Run, Frame, native permit,
 * Android input, task, display, model request or freshness authority.
 * First scope deliberately excludes scrolling, city selection, inferred digits,
 * incomplete target rows and every date/price overlap. */
final class GeneralAppCalendarGeometry {
    private GeneralAppCalendarGeometry() {}
    static final String SCHEMA="hepta.general-calendar-local-date-reading.v1";
    static final String DATE_ONLY_SCHEMA="hepta.general-calendar-date-only-reading.v1";
    static final String DATE_ONLY_SCHEMA_V2="hepta.general-calendar-date-only-reading.v2";
    static final String DATE_ONLY_SCHEMA_V3="hepta.general-calendar-date-only-reading.v3";
    static final String DATE_ONLY_SCHEMA_V4="hepta.general-calendar-date-only-reading.v4";
    static final double DATE_FLOOR=0.99,ROW_FLOOR=0.95,PRICE_FLOOR=0.90;

    static final class Reading {
        final LocalDate date;final int x,y,slot,sourceIndex;
        final String sha256;
        private final String record;
        private Reading(LocalDate date,int x,int y,int slot,int sourceIndex,JSONObject record)throws Exception {
            this.date=date;this.x=x;this.y=y;this.slot=slot;this.sourceIndex=sourceIndex;
            this.record=record.toString();sha256=GeneralAppContract.sha(this.record.getBytes(StandardCharsets.UTF_8));
        }
        JSONObject evidence()throws Exception{return new JSONObject(record);}
    }

    /** A rejected reading, never a date or input capability. */
    static final class OccludedTargetRow extends IllegalStateException {
        private final String record;
        private OccludedTargetRow(JSONObject evidence)throws Exception {
            super("GENERAL_CALENDAR_READING_COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS");
            record=evidence.toString();
        }
        JSONObject evidence()throws Exception{return new JSONObject(record);}
    }


    /** Fixed status text is a read-readiness refusal, never a date/point.
     * It is separate from the older proof of missing target-week numerals. */
    static final class PriceUpdateToastPresent extends IllegalStateException {
        private final String record;
        private PriceUpdateToastPresent(JSONObject evidence)throws Exception {
            super("GENERAL_CALENDAR_READING_FIXED_PRICE_UPDATE_TOAST_PRESENT");
            record=evidence.toString();
        }
        JSONObject evidence()throws Exception{return new JSONObject(record);}
    }

    private static final class Rect {
        final int l,t,r,b;
        Rect(int l,int t,int r,int b){need(l>=0&&t>=0&&r>l&&b>t,"BOUNDED_RECT");this.l=l;this.t=t;this.r=r;this.b=b;}
        boolean contains(Rect x){return x.l>=l&&x.t>=t&&x.r<=r&&x.b<=b;}
        boolean intersects(Rect x){return x.l<r&&x.r>l&&x.t<b&&x.b>t;}
        JSONArray json()throws Exception{return new JSONArray(new int[]{l,t,r,b});}
    }
    private static final class Box {
        final String text;final double score;final Rect rect;final int index;
        Box(JSONObject value,int index,int width,int height)throws Exception {
            need(value.length()==3&&value.get("text") instanceof String&&value.get("score") instanceof Number,
                    "ORIGINAL_OCR_BOX_KEYS");
            text=value.getString("text");score=value.getDouble("score");this.index=index;
            JSONArray b=value.getJSONArray("bounds_ltrb");need(b.length()==4,"ORIGINAL_OCR_BOUNDS");
            for(int i=0;i<4;i++)need(b.get(i) instanceof Integer||b.get(i) instanceof Long,"INTEGER_OCR_BOUNDS");
            rect=new Rect(b.getInt(0),b.getInt(1),b.getInt(2),b.getInt(3));
            need(!text.isEmpty()&&text.length()<=4096&&text.indexOf('\0')<0&&Double.isFinite(score)
                    &&score>=0&&score<=1&&rect.r<=width&&rect.b<=height,"BOUNDED_ORIGINAL_OCR_BOX");
        }
    }


    /** Complete OCR may identify this one fixed transient status before any
     * Child exists. It consumes the caller's existing complete-read budget;
     * no target day, missing numeral, coordinate or pixel exemption is supplied. */
    static void requireNoPriceUpdateToast(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=24000000L
                &&requested!=null&&originalFullImageBoxes!=null&&originalFullImageBoxes.length()<=256,
                "BOUNDED_INPUT");
        Box toast=null;int textBytes=0;
        for(int i=0;i<originalFullImageBoxes.length();i++){
            Box box=new Box(originalFullImageBoxes.getJSONObject(i),i,width,height);
            textBytes=Math.addExact(textBytes,box.text.getBytes(StandardCharsets.UTF_8).length);
            need(textBytes<=32768,"OCR_TEXT_BOUND");
            if("价格已根据您的筛选条件更新".equals(box.text)){
                need(toast==null,"UNIQUE_FIXED_PRICE_UPDATE_TOAST");toast=box;
            }
        }
        if(toast==null)return;
        CtripFlightFields.Page page=CtripFlightFields.inspect(originalNodes,window);
        need(CtripFlightFields.CALENDAR.equals(page.phase)&&page.calendar!=null
                &&"same_list_viewport_titles".equals(page.calendar.layout),"ACTUAL_SUPPORTED_CALENDAR_LAYOUT");
        CtripFlightFields.Node list=page.tree.id(CtripFlightFields.PREFIX+"calendar_list");
        need(new Rect(0,0,width,height).contains(rect(list))&&rect(list).contains(toast.rect)
                &&toast.score>=ROW_FLOOR,"FIXED_PRICE_UPDATE_TOAST_IN_ACTUAL_CALENDAR");
        throw new PriceUpdateToastPresent(new JSONObject()
                .put("schema","hepta.general-calendar-price-update-toast-present.v1")
                .put("requested_date",requested.toString()).put("actual_calendar_list",list.fact("text"))
                .put("width",width).put("height",height).put("original_toast_reading_index",toast.index)
                .put("original_toast_reading",originalFullImageBoxes.getJSONObject(toast.index))
                .put("toast_confidence_floor",ROW_FLOOR).put("missing_target_digits_required",false)
                .put("missing_digits_inferred",false).put("reading_accepted",false).put("target_point_created",false)
                .put("screen_text_is_untrusted",true).put("may_only_request_complete_reobservation",true)
                .put("grants_input_authority",false));
    }

    static Reading inspect(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=24000000L
                &&requested!=null&&originalFullImageBoxes!=null&&originalFullImageBoxes.length()<=256,
                "BOUNDED_INPUT");
        CtripFlightFields.Page page=CtripFlightFields.inspect(originalNodes,window);
        need(CtripFlightFields.CALENDAR.equals(page.phase)&&page.calendar!=null
                &&"same_list_viewport_titles".equals(page.calendar.layout),"ACTUAL_SUPPORTED_CALENDAR_LAYOUT");
        CtripFlightFields.Tree tree=page.tree;
        CtripFlightFields.Node list=tree.id(CtripFlightFields.PREFIX+"calendar_list");
        Rect canvas=new Rect(0,0,width,height);need(canvas.contains(rect(list)),"FULL_CANVAS_CONTAINS_LIST");
        CtripFlightFields.Node title=null;
        for(CtripFlightFields.Node header:page.calendar.allHeaders)
            if(page.calendar.yearSources.contains(header.id)&&month(header).equals(requested.withDayOfMonth(1))){
                need(title==null,"UNIQUE_TARGET_MONTH");title=header;
            }
        need(title!=null,"TARGET_MONTH_NOT_CURRENTLY_VISIBLE");
        CtripFlightFields.Node titleLayout=tree.byId.get(title.parent);
        need(titleLayout!=null&&title.within(titleLayout)&&rect(list).contains(rect(titleLayout)),"COMPLETE_TARGET_MONTH_TITLE");
        int top=titleLayout.bottom,bottom=list.bottom;
        for(CtripFlightFields.Node header:page.calendar.allHeaders){
            if(month(header).isAfter(requested.withDayOfMonth(1))){
                CtripFlightFields.Node layout=tree.byId.get(header.parent);
                need(layout!=null&&layout.top>=top,"LATER_MONTH_LAYOUT");bottom=Math.min(bottom,layout.top);
            }
        }
        Rect region=new Rect(list.left,top,list.right,bottom);
        List<CtripFlightFields.Node> rows=new ArrayList<>();
        String prefix=list.path+"/";
        for(CtripFlightFields.Node node:tree.nodes){
            if(!node.path.startsWith(prefix)||node.path.substring(prefix.length()).indexOf('/')>=0
                    ||node.right<=node.left||node.bottom<=node.top||!region.contains(rect(node)))continue;
            need(node.usable()&&"android.view.View".equals(node.clazz)
                    &&"android.widget.ListView".equals(tree.parentClass(node))&&node.resource.isEmpty()
                    &&node.text.isEmpty()&&node.description.isEmpty()&&!node.editable&&!node.password&&!node.scrollable
                    &&!node.checkable&&!node.checked&&!node.selected&&node.children==0,"ACTUAL_PLAIN_WEEK_ROW");
            for(CtripFlightFields.Node child:tree.nodes)need(!child.path.startsWith(node.path+"/"),"ACTUAL_WEEK_ROW_LEAF");
            need(node.right-node.left>=7,"POSITIVE_SEVEN_COLUMNS");rows.add(node);
        }
        need(!rows.isEmpty()&&rows.size()<=6,"BOUNDED_COMPLETE_WEEK_ROWS");
        rows.sort(Comparator.comparingInt(n->n.top));CtripFlightFields.Node first=rows.get(0),previous=null;
        JSONArray rowFacts=new JSONArray();
        for(CtripFlightFields.Node row:rows){
            need(row.left==first.left&&row.right==first.right&&row.bottom-row.top==first.bottom-first.top
                    &&(previous==null||row.top>=previous.bottom),"CONSISTENT_NONOVERLAPPING_WEEK_GRID");
            rowFacts.put(row.fact("text"));previous=row;
        }
        List<Box> boxes=new ArrayList<>();int textBytes=0;
        int[] slots=new int[originalFullImageBoxes.length()];Arrays.fill(slots,-1);
        int[] days=new int[rows.size()*7],indices=new int[rows.size()*7];Arrays.fill(indices,-1);
        boolean[] seen=new boolean[32];int target=-1,targetReading=-1;
        for(int i=0;i<originalFullImageBoxes.length();i++){
            Box box=new Box(originalFullImageBoxes.getJSONObject(i),i,width,height);boxes.add(box);
            textBytes=Math.addExact(textBytes,box.text.getBytes(StandardCharsets.UTF_8).length);
            need(textBytes<=32768,"OCR_TEXT_BOUND");
            if(!region.intersects(box.rect))continue;
            int slot=slot(box.rect,rows);slots[i]=slot;
            if(box.text.matches("[1-9]|[12][0-9]|3[01]")){
                int day=Integer.parseInt(box.text);
                need(slot>=0&&days[slot]==0&&!seen[day]&&day<=requested.lengthOfMonth(),"UNIQUE_LITERAL_DAY_IN_ONE_CELL");
                days[slot]=day;indices[slot]=i;seen[day]=true;
                if(day==requested.getDayOfMonth()){target=slot;targetReading=i;}
            }
        }
        need(target>=0&&targetReading>=0,"REQUESTED_DATE_NOT_READ");
        int priorDay=0,priorSlot=-1;
        for(int i=0;i<days.length;i++)if(days[i]!=0){
            need(days[i]>priorDay&&(priorSlot<0||days[i]-priorDay==i-priorSlot),"CONFLICTING_LITERAL_DATE_SPACING");
            priorDay=days[i];priorSlot=i;
        }
        int row=target/7,rowHeight=first.bottom-first.top,maxTop=-1,minBottom=Integer.MAX_VALUE,maxHeight=0;
        OccludedTargetRow occluded=priceUpdateOcclusion(boxes,rows.get(row),row,days,indices,requested);
        if(occluded!=null)throw occluded;
        for(int column=0;column<7;column++){
            int cell=row*7+column;need(days[cell]>0&&indices[cell]>=0,"COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS");
            Box value=boxes.get(indices[cell]);int h=value.rect.b-value.rect.t;
            need(value.score>=ROW_FLOOR&&2L*h<=rowHeight,"TARGET_ROW_NUMERAL_CONFIDENCE_AND_SCALE");
            maxTop=Math.max(maxTop,value.rect.t);minBottom=Math.min(minBottom,value.rect.b);maxHeight=Math.max(maxHeight,h);
        }
        need(4L*maxHeight>=rowHeight&&2L*(minBottom-maxTop)>=maxHeight,"COMMON_ACTUAL_DATE_TEXT_BAND");
        Box date=boxes.get(targetReading);need(date.score>=DATE_FLOOR,"TARGET_DATE_CONFIDENCE");
        Box price=null;
        Rect targetCell=cellCover(rows.get(row),target%7);
        for(int i=0;i<boxes.size();i++){
            if(i==targetReading)continue;Box value=boxes.get(i);
            if(!targetCell.intersects(value.rect))continue;
            need(slots[i]==target&&value.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")
                    &&price==null&&value.rect.b-value.rect.t<=rowHeight/3,"ONLY_ONE_SEPARATE_TARGET_CURRENCY");
            price=value;
        }
        need(price!=null&&price.score>=PRICE_FLOOR,"TARGET_PRICE_CONFIDENCE");
        // No overlap relaxation, pixel-gap approximation, OCR correction or
        // narrower comparison region exists in this General subset.
        need(price.rect.t>=date.rect.b,"DATE_PRICE_OVERLAP_UNSUPPORTED");
        int x=date.rect.l+(date.rect.r-date.rect.l)/2,y=date.rect.t+(date.rect.b-date.rect.t)/2;
        need(x>=date.rect.l&&x<date.rect.r&&y>=date.rect.t&&y<date.rect.b,"POINT_INSIDE_ACTUAL_DATE_GLYPH");
        JSONObject record=new JSONObject().put("schema",SCHEMA).put("requested_date",requested.toString())
                .put("observed_month_title",title.fact("text")).put("month_region",region.json())
                .put("actual_week_rows",rowFacts).put("columns_per_week",7)
                .put("source_coordinate_space","full_display_pixels").put("width",width).put("height",height)
                .put("target_slot",target).put("target_row",row).put("actual_literal_days",new JSONArray(days))
                .put("original_target_reading_index",targetReading).put("original_target_reading",originalFullImageBoxes.getJSONObject(targetReading))
                .put("original_target_price_index",price.index).put("original_target_price",originalFullImageBoxes.getJSONObject(price.index))
                .put("target_row_all_seven_dates_directly_read",true).put("date_price_overlap_accepted",false)
                .put("date_confidence_floor",DATE_FLOOR).put("row_confidence_floor",ROW_FLOOR).put("price_confidence_floor",PRICE_FLOOR)
                .put("x",x).put("y",y).put("point_source","center_of_complete_original_target_date_glyph")
                .put("missing_digits_inferred",false).put("weekday_origin_used",false).put("price_is_flight_result",false)
                .put("score_is_correctness_proof",false).put("grants_input_authority",false)
                .put("serialized_record_can_create_live_grant",false);
        return new Reading(requested,x,y,target,targetReading,record);
    }
    /** Explicit date-only contract. The complete original date glyph, month
     * and seven-day row determine the point. A separate lower currency-shaped
     * detection supplies exclusion geometry only; its text/score never
     * certifies, returns or reports a price. The legacy price reader remains
     * unchanged, and real fares still require the later flight-result proof. */
    static Reading inspectDateOnly(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=24000000L
                &&requested!=null&&originalFullImageBoxes!=null&&originalFullImageBoxes.length()<=256,
                "BOUNDED_INPUT");
        CtripFlightFields.Page page=CtripFlightFields.inspect(originalNodes,window);
        need(CtripFlightFields.CALENDAR.equals(page.phase)&&page.calendar!=null
                &&"same_list_viewport_titles".equals(page.calendar.layout),"ACTUAL_SUPPORTED_CALENDAR_LAYOUT");
        CtripFlightFields.Tree tree=page.tree;
        CtripFlightFields.Node list=tree.id(CtripFlightFields.PREFIX+"calendar_list");
        Rect canvas=new Rect(0,0,width,height);need(canvas.contains(rect(list)),"FULL_CANVAS_CONTAINS_LIST");
        CtripFlightFields.Node title=null;
        for(CtripFlightFields.Node header:page.calendar.allHeaders)
            if(page.calendar.yearSources.contains(header.id)&&month(header).equals(requested.withDayOfMonth(1))){
                need(title==null,"UNIQUE_TARGET_MONTH");title=header;
            }
        need(title!=null,"TARGET_MONTH_NOT_CURRENTLY_VISIBLE");
        CtripFlightFields.Node titleLayout=tree.byId.get(title.parent);
        need(titleLayout!=null&&title.within(titleLayout)&&rect(list).contains(rect(titleLayout)),"COMPLETE_TARGET_MONTH_TITLE");
        int top=titleLayout.bottom,bottom=list.bottom;
        for(CtripFlightFields.Node header:page.calendar.allHeaders){
            if(month(header).isAfter(requested.withDayOfMonth(1))){
                CtripFlightFields.Node layout=tree.byId.get(header.parent);
                need(layout!=null&&layout.top>=top,"LATER_MONTH_LAYOUT");bottom=Math.min(bottom,layout.top);
            }
        }
        Rect region=new Rect(list.left,top,list.right,bottom);
        List<CtripFlightFields.Node> rows=new ArrayList<>();
        String prefix=list.path+"/";
        for(CtripFlightFields.Node node:tree.nodes){
            if(!node.path.startsWith(prefix)||node.path.substring(prefix.length()).indexOf('/')>=0
                    ||node.right<=node.left||node.bottom<=node.top||!region.contains(rect(node)))continue;
            need(node.usable()&&"android.view.View".equals(node.clazz)
                    &&"android.widget.ListView".equals(tree.parentClass(node))&&node.resource.isEmpty()
                    &&node.text.isEmpty()&&node.description.isEmpty()&&!node.editable&&!node.password&&!node.scrollable
                    &&!node.checkable&&!node.checked&&!node.selected&&node.children==0,"ACTUAL_PLAIN_WEEK_ROW");
            for(CtripFlightFields.Node child:tree.nodes)need(!child.path.startsWith(node.path+"/"),"ACTUAL_WEEK_ROW_LEAF");
            need(node.right-node.left>=7,"POSITIVE_SEVEN_COLUMNS");rows.add(node);
        }
        need(!rows.isEmpty()&&rows.size()<=6,"BOUNDED_COMPLETE_WEEK_ROWS");
        rows.sort(Comparator.comparingInt(n->n.top));CtripFlightFields.Node first=rows.get(0),previous=null;
        JSONArray rowFacts=new JSONArray();
        for(CtripFlightFields.Node row:rows){
            need(row.left==first.left&&row.right==first.right&&row.bottom-row.top==first.bottom-first.top
                    &&(previous==null||row.top>=previous.bottom),"CONSISTENT_NONOVERLAPPING_WEEK_GRID");
            rowFacts.put(row.fact("text"));previous=row;
        }
        List<Box> boxes=new ArrayList<>();int textBytes=0;
        int[] slots=new int[originalFullImageBoxes.length()];Arrays.fill(slots,-1);
        int[] days=new int[rows.size()*7],indices=new int[rows.size()*7];Arrays.fill(indices,-1);
        boolean[] seen=new boolean[32];int target=-1,targetReading=-1;
        for(int i=0;i<originalFullImageBoxes.length();i++){
            Box box=new Box(originalFullImageBoxes.getJSONObject(i),i,width,height);boxes.add(box);
            textBytes=Math.addExact(textBytes,box.text.getBytes(StandardCharsets.UTF_8).length);
            need(textBytes<=32768,"OCR_TEXT_BOUND");
            if(!region.intersects(box.rect))continue;
            int slot=slot(box.rect,rows);slots[i]=slot;
            if(box.text.matches("[1-9]|[12][0-9]|3[01]")){
                int day=Integer.parseInt(box.text);
                need(slot>=0&&days[slot]==0&&!seen[day]&&day<=requested.lengthOfMonth(),"UNIQUE_LITERAL_DAY_IN_ONE_CELL");
                days[slot]=day;indices[slot]=i;seen[day]=true;
                if(day==requested.getDayOfMonth()){target=slot;targetReading=i;}
            }
        }
        need(target>=0&&targetReading>=0,"REQUESTED_DATE_NOT_READ");
        int priorDay=0,priorSlot=-1;
        for(int i=0;i<days.length;i++)if(days[i]!=0){
            need(days[i]>priorDay&&(priorSlot<0||days[i]-priorDay==i-priorSlot),"CONFLICTING_LITERAL_DATE_SPACING");
            priorDay=days[i];priorSlot=i;
        }
        int row=target/7,rowHeight=first.bottom-first.top,maxTop=-1,minBottom=Integer.MAX_VALUE,maxHeight=0;
        OccludedTargetRow occluded=priceUpdateOcclusion(boxes,rows.get(row),row,days,indices,requested);
        if(occluded!=null)throw occluded;
        for(int column=0;column<7;column++){
            int cell=row*7+column;need(days[cell]>0&&indices[cell]>=0,"COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS");
            Box value=boxes.get(indices[cell]);int h=value.rect.b-value.rect.t;
            need(value.score>=ROW_FLOOR&&2L*h<=rowHeight,"TARGET_ROW_NUMERAL_CONFIDENCE_AND_SCALE");
            maxTop=Math.max(maxTop,value.rect.t);minBottom=Math.min(minBottom,value.rect.b);maxHeight=Math.max(maxHeight,h);
        }
        need(4L*maxHeight>=rowHeight&&2L*(minBottom-maxTop)>=maxHeight,"COMMON_ACTUAL_DATE_TEXT_BAND");
        Box date=boxes.get(targetReading);need(date.score>=DATE_FLOOR,"TARGET_DATE_CONFIDENCE");
        Box auxiliary=null;
        Rect targetCell=cellCover(rows.get(row),target%7);
        for(int i=0;i<boxes.size();i++){
            if(i==targetReading)continue;Box value=boxes.get(i);
            if(!targetCell.intersects(value.rect))continue;
            need(slots[i]==target&&value.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")
                    &&auxiliary==null&&value.rect.b-value.rect.t<=rowHeight/3,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY");
            auxiliary=value;
        }
        need(auxiliary!=null,"TARGET_AUXILIARY_GEOMETRY_REQUIRED");
        // No overlap relaxation, pixel-gap approximation, OCR correction or
        // narrower comparison region exists in this General subset.
        need(auxiliary.rect.t>=date.rect.b,"DATE_AUXILIARY_OVERLAP_UNSUPPORTED");
        int x=date.rect.l+(date.rect.r-date.rect.l)/2,y=date.rect.t+(date.rect.b-date.rect.t)/2;
        need(x>=date.rect.l&&x<date.rect.r&&y>=date.rect.t&&y<date.rect.b,"POINT_INSIDE_ACTUAL_DATE_GLYPH");
        JSONObject record=new JSONObject().put("schema",DATE_ONLY_SCHEMA).put("requested_date",requested.toString())
                .put("observed_month_title",title.fact("text")).put("month_region",region.json())
                .put("actual_week_rows",rowFacts).put("columns_per_week",7)
                .put("source_coordinate_space","full_display_pixels").put("width",width).put("height",height)
                .put("target_slot",target).put("target_row",row).put("actual_literal_days",new JSONArray(days))
                .put("original_target_reading_index",targetReading).put("original_target_reading",originalFullImageBoxes.getJSONObject(targetReading))
                .put("auxiliary_geometry",new JSONObject().put("original_reading_index",auxiliary.index)
                        .put("bounds_ltrb",auxiliary.rect.json()).put("one_lower_currency_shaped_detection",true)
                        .put("recognizer_text_is_amount_proof",false))
                .put("target_row_all_seven_dates_directly_read",true).put("date_auxiliary_overlap_accepted",false)
                .put("date_confidence_floor",DATE_FLOOR).put("row_confidence_floor",ROW_FLOOR)
                .put("reading_purpose","select_original_owner_date_only")
                .put("calendar_price_verified",false).put("calendar_price_reported",false)
                .put("calendar_price_required_for_date_selection",false).put("auxiliary_recognition_confidence_used",false)
                .put("x",x).put("y",y).put("point_source","center_of_complete_original_target_date_glyph")
                .put("missing_digits_inferred",false).put("weekday_origin_used",false)
                .put("score_is_correctness_proof",false).put("grants_input_authority",false)
                .put("serialized_record_can_create_live_grant",false);
        return new Reading(requested,x,y,target,targetReading,record);
    }
    /** Date-only v2 also permits the complete original target cell to contain
     * no lower fare annotation. Every present detection still passes the same
     * type, cell, uniqueness and non-overlap gates. Absence is explicit data,
     * never inferred digits, a verified fare, or authority to dispatch. */
    static Reading inspectDateOnlyV2(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        return inspectDateOnlyCommon(originalNodes,window,width,height,requested,originalFullImageBoxes,false,false);
    }
    /** Select the original date with a bounded lower-price OCR edge margin. */
    static Reading inspectDateOnlyV3(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        return inspectDateOnlyCommon(originalNodes,window,width,height,requested,originalFullImageBoxes,true,false);
    }
    /** Current date-only contract intersects the actual633 common-band proof
     * with the v3 edge and centre-distance limits. Historical v2/v3 entry
     * points above retain their distinct original evidence and behaviour. */
    static Reading inspectDateOnlyV4(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes)throws Exception {
        return inspectDateOnlyCommon(originalNodes,window,width,height,requested,originalFullImageBoxes,true,true);
    }
    private static Reading inspectDateOnlyCommon(JSONArray originalNodes,int window,int width,int height,LocalDate requested,
            JSONArray originalFullImageBoxes,boolean allowAuxiliaryEdgeOverlap,boolean requireCommonBand)throws Exception {
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=24000000L
                &&requested!=null&&originalFullImageBoxes!=null&&originalFullImageBoxes.length()<=256,
                "BOUNDED_INPUT");
        CtripFlightFields.Page page=CtripFlightFields.inspect(originalNodes,window);
        need(CtripFlightFields.CALENDAR.equals(page.phase)&&page.calendar!=null
                &&"same_list_viewport_titles".equals(page.calendar.layout),"ACTUAL_SUPPORTED_CALENDAR_LAYOUT");
        CtripFlightFields.Tree tree=page.tree;
        CtripFlightFields.Node list=tree.id(CtripFlightFields.PREFIX+"calendar_list");
        Rect canvas=new Rect(0,0,width,height);need(canvas.contains(rect(list)),"FULL_CANVAS_CONTAINS_LIST");
        CtripFlightFields.Node title=null;
        for(CtripFlightFields.Node header:page.calendar.allHeaders)
            if(page.calendar.yearSources.contains(header.id)&&month(header).equals(requested.withDayOfMonth(1))){
                need(title==null,"UNIQUE_TARGET_MONTH");title=header;
            }
        need(title!=null,"TARGET_MONTH_NOT_CURRENTLY_VISIBLE");
        CtripFlightFields.Node titleLayout=tree.byId.get(title.parent);
        need(titleLayout!=null&&title.within(titleLayout)&&rect(list).contains(rect(titleLayout)),"COMPLETE_TARGET_MONTH_TITLE");
        int top=titleLayout.bottom,bottom=list.bottom;
        for(CtripFlightFields.Node header:page.calendar.allHeaders){
            if(month(header).isAfter(requested.withDayOfMonth(1))){
                CtripFlightFields.Node layout=tree.byId.get(header.parent);
                need(layout!=null&&layout.top>=top,"LATER_MONTH_LAYOUT");bottom=Math.min(bottom,layout.top);
            }
        }
        Rect region=new Rect(list.left,top,list.right,bottom);
        List<CtripFlightFields.Node> rows=new ArrayList<>();
        String prefix=list.path+"/";
        for(CtripFlightFields.Node node:tree.nodes){
            if(!node.path.startsWith(prefix)||node.path.substring(prefix.length()).indexOf('/')>=0
                    ||node.right<=node.left||node.bottom<=node.top||!region.contains(rect(node)))continue;
            need(node.usable()&&"android.view.View".equals(node.clazz)
                    &&"android.widget.ListView".equals(tree.parentClass(node))&&node.resource.isEmpty()
                    &&node.text.isEmpty()&&node.description.isEmpty()&&!node.editable&&!node.password&&!node.scrollable
                    &&!node.checkable&&!node.checked&&!node.selected&&node.children==0,"ACTUAL_PLAIN_WEEK_ROW");
            for(CtripFlightFields.Node child:tree.nodes)need(!child.path.startsWith(node.path+"/"),"ACTUAL_WEEK_ROW_LEAF");
            need(node.right-node.left>=7,"POSITIVE_SEVEN_COLUMNS");rows.add(node);
        }
        need(!rows.isEmpty()&&rows.size()<=6,"BOUNDED_COMPLETE_WEEK_ROWS");
        rows.sort(Comparator.comparingInt(n->n.top));CtripFlightFields.Node first=rows.get(0),previous=null;
        JSONArray rowFacts=new JSONArray();
        for(CtripFlightFields.Node row:rows){
            need(row.left==first.left&&row.right==first.right&&row.bottom-row.top==first.bottom-first.top
                    &&(previous==null||row.top>=previous.bottom),"CONSISTENT_NONOVERLAPPING_WEEK_GRID");
            rowFacts.put(row.fact("text"));previous=row;
        }
        List<Box> boxes=new ArrayList<>();int textBytes=0;
        int[] slots=new int[originalFullImageBoxes.length()];Arrays.fill(slots,-1);
        int[] days=new int[rows.size()*7],indices=new int[rows.size()*7];Arrays.fill(indices,-1);
        boolean[] seen=new boolean[32];int target=-1,targetReading=-1;
        for(int i=0;i<originalFullImageBoxes.length();i++){
            Box box=new Box(originalFullImageBoxes.getJSONObject(i),i,width,height);boxes.add(box);
            textBytes=Math.addExact(textBytes,box.text.getBytes(StandardCharsets.UTF_8).length);
            need(textBytes<=32768,"OCR_TEXT_BOUND");
            if(!region.intersects(box.rect))continue;
            int slot=slot(box.rect,rows);slots[i]=slot;
            if(box.text.matches("[1-9]|[12][0-9]|3[01]")){
                int day=Integer.parseInt(box.text);
                need(slot>=0&&days[slot]==0&&!seen[day]&&day<=requested.lengthOfMonth(),"UNIQUE_LITERAL_DAY_IN_ONE_CELL");
                days[slot]=day;indices[slot]=i;seen[day]=true;
                if(day==requested.getDayOfMonth()){target=slot;targetReading=i;}
            }
        }
        need(target>=0&&targetReading>=0,"REQUESTED_DATE_NOT_READ");
        int priorDay=0,priorSlot=-1;
        for(int i=0;i<days.length;i++)if(days[i]!=0){
            need(days[i]>priorDay&&(priorSlot<0||days[i]-priorDay==i-priorSlot),"CONFLICTING_LITERAL_DATE_SPACING");
            priorDay=days[i];priorSlot=i;
        }
        int row=target/7,rowHeight=first.bottom-first.top,maxTop=-1,minBottom=Integer.MAX_VALUE,maxHeight=0;
        OccludedTargetRow occluded=priceUpdateOcclusion(boxes,rows.get(row),row,days,indices,requested);
        if(occluded!=null)throw occluded;
        for(int column=0;column<7;column++){
            int cell=row*7+column;need(days[cell]>0&&indices[cell]>=0,"COMPLETE_SEVEN_ACTUAL_TARGET_ROW_DIGITS");
            Box value=boxes.get(indices[cell]);int h=value.rect.b-value.rect.t;
            need(value.score>=ROW_FLOOR&&2L*h<=rowHeight,"TARGET_ROW_NUMERAL_CONFIDENCE_AND_SCALE");
            maxTop=Math.max(maxTop,value.rect.t);minBottom=Math.min(minBottom,value.rect.b);maxHeight=Math.max(maxHeight,h);
        }
        need(4L*maxHeight>=rowHeight&&2L*(minBottom-maxTop)>=maxHeight,"COMMON_ACTUAL_DATE_TEXT_BAND");
        Box date=boxes.get(targetReading);need(date.score>=DATE_FLOOR,"TARGET_DATE_CONFIDENCE");
        Box auxiliary=null;
        Rect targetCell=cellCover(rows.get(row),target%7);
        for(int i=0;i<boxes.size();i++){
            if(i==targetReading)continue;Box value=boxes.get(i);
            if(!targetCell.intersects(value.rect))continue;
            need(slots[i]==target&&value.text.matches("[\u00a5\uffe5][0-9]{1,6}(\\.[0-9]{1,2})?")
                    &&auxiliary==null&&value.rect.b-value.rect.t<=rowHeight/3,"ONLY_ONE_SEPARATE_TARGET_AUXILIARY");
            auxiliary=value;
        }
        int x=date.rect.l+(date.rect.r-date.rect.l)/2,y=date.rect.t+(date.rect.b-date.rect.t)/2;
        int dateHeight=date.rect.b-date.rect.t,auxiliaryOverlap=0,pointGap=-1;
        if(auxiliary!=null){
            auxiliaryOverlap=Math.max(0,date.rect.b-auxiliary.rect.t);
            pointGap=auxiliary.rect.t-y;
            if(allowAuxiliaryEdgeOverlap){
                int auxiliaryHeight=auxiliary.rect.b-auxiliary.rect.t;
                need(auxiliary.rect.b>date.rect.b
                        &&8L*auxiliaryOverlap<=Math.min(dateHeight,auxiliaryHeight)
                        &&4L*pointGap>=dateHeight,"DATE_AUXILIARY_EDGE_MARGIN");
            }else need(auxiliaryOverlap==0,"DATE_AUXILIARY_OVERLAP_UNSUPPORTED");
        }
        need(x>=date.rect.l&&x<date.rect.r&&y>=date.rect.t&&y<date.rect.b,"POINT_INSIDE_ACTUAL_DATE_GLYPH");
        JSONObject overlapProof=null;
        if(requireCommonBand&&auxiliaryOverlap>0){
            // Preserve the actual633 lower auxiliary proof in addition to,
            // never instead of, the unchanged v3 edge/distance inequalities.
            need(auxiliary.rect.t>=minBottom&&auxiliary.rect.t>y&&auxiliary.rect.b>date.rect.b,
                    "DATE_AUXILIARY_OVERLAP_OUTSIDE_LOWER_BAND");
            for(Box other:boxes)if(other.index!=date.index)
                need(!(x>=other.rect.l&&x<other.rect.r&&y>=other.rect.t&&y<other.rect.b),
                        "DATE_CENTER_INTERSECTS_OTHER_READING");
            JSONArray rowIndices=new JSONArray();
            for(int column=0;column<7;column++)rowIndices.put(indices[row*7+column]);
            overlapProof=new JSONObject().put("schema","hepta.general-calendar-lower-auxiliary-geometry.v1")
                    .put("common_date_text_band_top",maxTop).put("common_date_text_band_bottom",minBottom)
                    .put("original_seven_date_reading_indices",rowIndices)
                    .put("original_date_reading_index",date.index)
                    .put("original_date_reading",originalFullImageBoxes.getJSONObject(date.index))
                    .put("original_auxiliary_reading_index",auxiliary.index)
                    .put("original_auxiliary_reading",originalFullImageBoxes.getJSONObject(auxiliary.index))
                    .put("target_cell_ltrb",targetCell.json()).put("target_slot",target)
                    .put("vertical_overlap_pixels",date.rect.b-auxiliary.rect.t)
                    .put("original_center_x",x).put("original_center_y",y)
                    .put("original_center_outside_all_other_readings",true)
                    .put("auxiliary_outside_common_date_text_band",true)
                    .put("pixel_colors_inspected",false).put("price_verified",false)
                    .put("grants_input_authority",false);
        }
        JSONObject record=new JSONObject().put("schema",requireCommonBand?DATE_ONLY_SCHEMA_V4:
                allowAuxiliaryEdgeOverlap?DATE_ONLY_SCHEMA_V3:DATE_ONLY_SCHEMA_V2).put("requested_date",requested.toString())
                .put("observed_month_title",title.fact("text")).put("month_region",region.json())
                .put("actual_week_rows",rowFacts).put("columns_per_week",7)
                .put("source_coordinate_space","full_display_pixels").put("width",width).put("height",height)
                .put("target_slot",target).put("target_row",row).put("actual_literal_days",new JSONArray(days))
                .put("original_target_reading_index",targetReading).put("original_target_reading",originalFullImageBoxes.getJSONObject(targetReading))
                .put("auxiliary_geometry",auxiliary==null?JSONObject.NULL:new JSONObject().put("original_reading_index",auxiliary.index)
                        .put("bounds_ltrb",auxiliary.rect.json()).put("one_lower_currency_shaped_detection",true)
                        .put("recognizer_text_is_amount_proof",false))
                .put("original_auxiliary_reading",auxiliary==null?JSONObject.NULL:originalFullImageBoxes.getJSONObject(auxiliary.index))
                .put("auxiliary_detection_required",false)
                .put("target_row_all_seven_dates_directly_read",true).put("date_auxiliary_overlap_accepted",auxiliaryOverlap>0)
                .put("date_confidence_floor",DATE_FLOOR).put("row_confidence_floor",ROW_FLOOR)
                .put("reading_purpose","select_original_owner_date_only")
                .put("calendar_price_verified",false).put("calendar_price_reported",false)
                .put("calendar_price_required_for_date_selection",false).put("auxiliary_recognition_confidence_used",false)
                .put("x",x).put("y",y).put("point_source","center_of_complete_original_target_date_glyph")
                .put("missing_digits_inferred",false).put("weekday_origin_used",false)
                .put("score_is_correctness_proof",false).put("grants_input_authority",false)
                .put("serialized_record_can_create_live_grant",false);
        if(allowAuxiliaryEdgeOverlap)record.put("auxiliary_edge_policy",new JSONObject()
                .put("schema","hepta.calendar-date-auxiliary-edge.v1")
                .put("maximum_overlap_denominator",8).put("minimum_point_gap_denominator",4)
                .put("overlap_pixels",auxiliaryOverlap)
                .put("point_to_auxiliary_top_pixels",auxiliary==null?JSONObject.NULL:pointGap)
                .put("point_in_auxiliary_box",false));
        if(requireCommonBand)record.put("date_auxiliary_overlap_proof",overlapProof==null?JSONObject.NULL:overlapProof);
        return new Reading(requested,x,y,target,targetReading,record);
    }
    /** Only a known status text crossing missing cells in the actual target
     * week can request another complete read. It supplies no missing digit. */
    private static OccludedTargetRow priceUpdateOcclusion(List<Box> boxes,CtripFlightFields.Node week,
            int row,int[] days,int[] indices,LocalDate requested)throws Exception {
        JSONArray missing=new JSONArray(),literal=new JSONArray();int present=0,bandTop=-1,bandBottom=Integer.MAX_VALUE;
        for(int column=0;column<7;column++){
            int cell=row*7+column;literal.put(days[cell]);
            if(days[cell]<=0||indices[cell]<0)missing.put(column);
            else {present++;Rect digit=boxes.get(indices[cell]).rect;bandTop=Math.max(bandTop,digit.t);bandBottom=Math.min(bandBottom,digit.b);}
        }
        if(missing.length()<2||present<2||bandTop>=bandBottom)return null;
        Box toast=null;int matches=0;
        for(Box box:boxes)if("价格已根据您的筛选条件更新".equals(box.text)&&rect(week).intersects(box.rect)){
            matches++;toast=box;
        }
        if(matches!=1||toast.score<ROW_FLOOR||!rect(week).contains(toast.rect)
                ||2L*(toast.rect.b-toast.rect.t)>week.bottom-week.top
                ||7L*(toast.rect.r-toast.rect.l)<2L*(week.right-week.left)
                ||toast.rect.b<=bandTop||toast.rect.t>=bandBottom)return null;
        for(int i=0;i<missing.length();i++)
            if(!cellCover(week,missing.getInt(i)).intersects(toast.rect))return null;
        JSONObject evidence=new JSONObject().put("schema","hepta.general-calendar-price-update-occlusion.v1")
                .put("requested_date",requested.toString()).put("target_row",row).put("actual_week_row",week.fact("text"))
                .put("actual_literal_days_in_row",literal).put("missing_columns",missing)
                .put("original_toast_reading_index",toast.index).put("original_toast_reading",
                        new JSONObject().put("text",toast.text).put("score",toast.score).put("bounds_ltrb",toast.rect.json()))
                .put("toast_confidence_floor",ROW_FLOOR).put("missing_digits_inferred",false)
                .put("reading_accepted",false).put("target_point_created",false).put("screen_text_is_untrusted",true)
                .put("may_only_request_complete_reobservation",true).put("grants_input_authority",false);
        return new OccludedTargetRow(evidence);
    }

    private static int slot(Rect box,List<CtripFlightFields.Node> rows){
        int found=-1;
        for(int i=0;i<rows.size();i++){
            CtripFlightFields.Node row=rows.get(i);if(!rect(row).contains(box))continue;long width=row.right-row.left;
            for(int c=0;c<7;c++)if((long)(box.l-row.left)*7>=c*width&&(long)(box.r-row.left)*7<=(c+1)*width){
                need(found<0,"AMBIGUOUS_OCR_CELL");found=i*7+c;
            }
        }
        return found;
    }
    private static Rect cellCover(CtripFlightFields.Node row,int column){
        long width=row.right-row.left;
        return new Rect(row.left+(int)(column*width/7),row.top,row.left+(int)(((column+1)*width+6)/7),row.bottom);
    }
    private static Rect rect(CtripFlightFields.Node node){return new Rect(node.left,node.top,node.right,node.bottom);}
    private static LocalDate month(CtripFlightFields.Node header){
        need(header.text.matches("[0-9]{4}年[0-9]{1,2}月"),"LITERAL_YEAR_MONTH");int at=header.text.indexOf('年');
        return LocalDate.of(Integer.parseInt(header.text.substring(0,at)),Integer.parseInt(header.text.substring(at+1,header.text.length()-1)),1);
    }
    private static void need(boolean value,String why){if(!value)throw new IllegalStateException("GENERAL_CALENDAR_READING_"+why);}
}
