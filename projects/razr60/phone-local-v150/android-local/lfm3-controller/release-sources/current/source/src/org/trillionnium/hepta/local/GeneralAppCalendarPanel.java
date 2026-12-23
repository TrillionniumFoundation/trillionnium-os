package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** Pure complete-AX panel data. No screenshot, Child, ticket or input authority.
 * Only the explicit empty top background sibling is outside this full-width
 * envelope; rounded panel corners, all months, titles and footer remain inside. */
final class GeneralAppCalendarPanel {
    static final String SCHEMA="hepta.general-calendar-complete-panel.v1";
    static final String REVISION="ctrip1779_complete_modal_calendar_v1";
    /** A recognized, well-typed calendar can lack this stricter panel layout.
     * Only initial scope selection may fall back to the old full-image path. */
    static final class Unsupported extends IllegalStateException {
        Unsupported(String reason){super("GENERAL_CALENDAR_PANEL_UNSUPPORTED_"+reason);}
    }
    final int width,height,top;
    final String sha256,readingSha256,date;
    private final String record;
    private GeneralAppCalendarPanel(int width,int height,int top,String date,String readingSha,JSONObject value)throws Exception {
        this.width=width;this.height=height;this.top=top;this.date=date;readingSha256=readingSha;
        record=value.toString();sha256=GeneralAppContract.sha(record.getBytes(StandardCharsets.UTF_8));
    }
    static GeneralAppCalendarPanel inspect(JSONArray nodes,int window,int width,int height,
            LocalDate requested,GeneralAppCalendarGeometry.Reading reading)throws Exception {
        need(width>0&&height>0&&width<=8192&&height<=8192&&(long)width*height<=16777216L
                &&window>=0&&requested!=null&&reading!=null&&requested.equals(reading.date),"INPUT");
        originalTypes(nodes);
        CtripFlightFields.Page page=CtripFlightFields.inspect(nodes,window);
        supported(CtripFlightFields.CALENDAR.equals(page.phase)&&page.calendar!=null
                &&"same_list_viewport_titles".equals(page.calendar.layout),"SUPPORTED_CALENDAR");
        CtripFlightFields.Tree t=page.tree;
        CtripFlightFields.Node root=t.byPath.get("0"),background=t.byPath.get("0/0"),close=t.byPath.get("0/1"),
                title=t.byPath.get("0/2"),filter=t.byPath.get("0/3"),list=t.byPath.get("0/4"),month=t.byPath.get("0/5"),footer=t.byPath.get("0/6");
        supported(root!=null&&background!=null&&close!=null&&title!=null&&filter!=null&&list!=null&&month!=null&&footer!=null,
                "COMPLETE_PANEL_ROLE_PATHS");
        supported("android.widget.FrameLayout".equals(root.clazz)&&root.parent.isEmpty()&&root.children==7
                &&root.left==0&&root.top==0&&root.right==width&&root.bottom==height
                &&root.resource.isEmpty()&&root.text.isEmpty()&&root.description.isEmpty()
                &&!root.clickable&&!root.scrollable&&!root.editable&&!root.password,"COMPLETE_ROOT");
        Map<String,Integer> children=new HashMap<>();
        for(CtripFlightFields.Node n:t.nodes)if(!n.parent.isEmpty())
            children.put(n.parent,children.getOrDefault(n.parent,0)+1);
        for(int i=0;i<t.nodes.size();i++){
            CtripFlightFields.Node n=t.nodes.get(i);
            supported(n.usable()&&!n.editable&&!n.password&&n.children==children.getOrDefault(n.id,0)
                    &&n.left>=0&&n.top>=0&&n.right<=width&&n.bottom<=height
                    &&nodes.getJSONObject(i).getString("hint").isEmpty(),"COMPLETE_VISIBLE_TREE");
            JSONArray actions=nodes.getJSONObject(i).getJSONArray("actions");
            supported(actions.length()<=64,"NODE_ACTION_BOUND");
            for(int j=0;j<actions.length();j++)supported(actions.getLong(j)>=0,"SUPPORTED_ACTION_CODE");
        }
        role(background,"view_calendar_title","android.view.View");
        role(close,"flight_calendar_close_btn","android.widget.ImageView");
        role(title,"flight_calendar_title","android.widget.TextView");
        role(filter,"switch_direct_flight","android.widget.Switch");
        role(list,"calendar_list","android.widget.ListView");
        role(month,"calendar_month_title_layout","android.widget.FrameLayout");
        role(footer,"price_change_disclaimer","android.widget.TextView");
        for(CtripFlightFields.Node n:Arrays.asList(background,close,title,filter,list,month,footer))
            supported(n.parent.equals(root.id),"ORIGINAL_ROOT_SIBLING");
        int top=background.bottom;
        supported(top>0&&4L*top<=height&&background.left==0&&background.top==0&&background.right==width
                &&background.children==0&&background.click()&&!background.scrollable
                &&background.text.isEmpty()&&background.description.isEmpty()
                &&!background.selected&&!background.checkable&&!background.checked,"ONLY_TOP_BACKGROUND_BAND");
        supported(close.top==top&&title.top==top&&close.bottom==title.bottom
                &&close.left==0&&close.right==title.left&&title.right<=width
                &&close.children==0&&title.children==0&&close.click()
                &&close.text.isEmpty()&&close.description.isEmpty()
                &&"选择出发日期".equals(title.text)&&title.description.isEmpty()
                &&!title.clickable&&!title.scrollable&&!close.scrollable,"TITLE_AND_CLOSE_BOUNDARY");
        supported(filter.children==0&&filter.click()&&filter.checkable&&!filter.scrollable
                &&filter.top>=title.bottom&&filter.bottom<=list.top
                &&filter.text.equals(filter.checked?"仅看直飞 开启":"仅看直飞 关闭")
                &&filter.description.isEmpty(),"ACTUAL_DIRECT_FLIGHT_SWITCH");
        supported(list.left==0&&list.right==width&&list.top>=title.bottom&&list.bottom==footer.top
                &&list.scrollable&&!list.clickable&&list.text.isEmpty()&&list.description.isEmpty()
                &&month.left==0&&month.right==width&&month.top==list.top&&month.bottom<=list.bottom
                &&month.click()&&!month.scrollable&&month.text.isEmpty()&&month.description.isEmpty()
                &&footer.left==0&&footer.right==width&&footer.bottom==height&&footer.children==0
                &&!footer.clickable&&!footer.scrollable&&footer.description.isEmpty()
                &&"所选日期为出发地日期，显示单成人价，变价频繁以实际支付价为准".equals(footer.text),
                "FULL_WIDTH_LIST_AND_FOOTER");
        for(CtripFlightFields.Node n:t.nodes)
            if(n!=root&&n!=background)supported(n.top>=top&&n.bottom<=height,"EVERY_OTHER_NODE_IN_PANEL");
        need(reading.x>=0&&reading.x<width&&reading.y>=top&&reading.y<height,"ACTUAL_DAY_POINT_IN_PANEL");
        JSONArray glyph=reading.evidence().getJSONObject("original_target_reading").getJSONArray("bounds_ltrb");
        need(glyph.getInt(0)>=0&&glyph.getInt(1)>=top&&glyph.getInt(2)<=width&&glyph.getInt(3)<=height
                &&reading.x>=glyph.getInt(0)&&reading.x<glyph.getInt(2)
                &&reading.y>=glyph.getInt(1)&&reading.y<glyph.getInt(3),"COMPLETE_ORIGINAL_DAY_GLYPH");
        JSONObject value=new JSONObject().put("schema",SCHEMA).put("revision",REVISION)
                .put("requested_date",requested.toString()).put("calendar_reading_sha256",reading.sha256)
                .put("width",width).put("height",height).put("panel_ltrb",new JSONArray(new int[]{0,top,width,height}))
                .put("complete_original_nodes_sha256",GeneralAppContract.sha(nodes.toString().getBytes(StandardCharsets.UTF_8)))
                .put("actual_node_count",t.nodes.size()).put("root",root.fact("text"))
                .put("excluded_top_background",background.fact("text")).put("close",close.fact("text"))
                .put("title",title.fact("text")).put("filter",filter.fact("text")).put("list",list.fact("text"))
                .put("viewport_month",month.fact("text")).put("footer",footer.fact("text"))
                .put("target_x",reading.x).put("target_y",reading.y).put("all_nonbackground_nodes_in_panel",true)
                .put("full_width_to_display_bottom",true).put("caller_supplied_rectangle",false)
                .put("cropped_source_image",false).put("grants_input_authority",false)
                .put("serialized_record_can_recreate_live_scope",false);
        return new GeneralAppCalendarPanel(width,height,top,requested.toString(),reading.sha256,value);
    }
    JSONObject evidence()throws Exception{return new JSONObject(record);}
    void requireSame(GeneralAppCalendarPanel current){
        need(current!=null&&current.width==width&&current.height==height&&current.top==top
                &&date.equals(current.date)&&readingSha256.equals(current.readingSha256)
                &&sha256.equals(current.sha256),"ORIGINAL_COMPLETE_PANEL_CHANGED");
    }
    private static void role(CtripFlightFields.Node n,String resource,String clazz){
        supported(n.resource.equals(CtripFlightFields.PREFIX+resource)&&n.clazz.equals(clazz),"CLOSED_ROLE_"+resource);
    }
    private static void originalTypes(JSONArray nodes)throws Exception{
        need(nodes!=null&&nodes.length()>0&&nodes.length()<=512,"COMPLETE_NODE_BOUND");
        for(int i=0;i<nodes.length();i++){
            JSONObject n=nodes.getJSONObject(i);
            for(String key:new String[]{"id","path","parent","resource","class","text","description","hint"})
                need(n.get(key) instanceof String,"NODE_STRING_TYPE");
            for(String key:new String[]{"visible","enabled","clickable","editable","password","scrollable","selected","checkable","checked"})
                need(n.get(key) instanceof Boolean,"NODE_BOOLEAN_TYPE");
            integer(n.get("window"),0,Integer.MAX_VALUE);integer(n.get("children"),Integer.MIN_VALUE,Integer.MAX_VALUE);
            JSONArray b=n.getJSONArray("bounds");need(b.length()==4,"NODE_BOUNDS_COUNT");
            for(int j=0;j<4;j++)integer(b.get(j),Integer.MIN_VALUE,Integer.MAX_VALUE);
            JSONArray a=n.getJSONArray("actions");
            for(int j=0;j<a.length();j++)integer(a.get(j),Integer.MIN_VALUE,Integer.MAX_VALUE);
        }
    }
    private static void integer(Object value,long low,long high){
        need(value instanceof Integer||value instanceof Long,"EXACT_INTEGER_TYPE");
        long actual=((Number)value).longValue();need(actual>=low&&actual<=high,"EXACT_INTEGER_RANGE");
    }
    private static void supported(boolean value,String reason){if(!value)throw new Unsupported(reason);}
    private static void need(boolean value,String reason){if(!value)throw new IllegalStateException("GENERAL_CALENDAR_PANEL_"+reason);}
}
