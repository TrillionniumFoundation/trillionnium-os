package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pure literal-field mapper for the observed Ctrip AX layouts. It consumes no
 * native Frame, model text, clock, receipt or installation pin. A page alone
 * proves neither an executed query nor a completed user task. */
final class CtripFlightFields {
    static final String PACKAGE="ctrip.android.view",PREFIX=PACKAGE+":id/";
    static final String FORM="form",CALENDAR="calendar",RESULTS="results",UNAVAILABLE="unavailable";
    private static final Pattern FORM_DATE=Pattern.compile("([0-9]{1,2})月([0-9]{1,2})日(今天|明天|后天|周[一二三四五六日天])");
    private static final Pattern MONTH=Pattern.compile("([0-9]{4})年([0-9]{1,2})月");
    private static final Pattern CARD=Pattern.compile("第([A-Z0-9]{2}[0-9]{3,4})航班");
    private static final Pattern AMOUNT=Pattern.compile("([1-9][0-9]{0,6}(?:\\.[0-9]{1,2})?) ?");
    private static final Set<String> DATE_IDS=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList("日期","前一天日期","当天日期","后一天日期")));
    private static final Set<String> DATE_CONTROLS=Collections.unmodifiableSet(new HashSet<String>(Arrays.asList("星期, 日期, 最低价","前一天时间","当天时间","后一天时间")));
    private CtripFlightFields(){}

    static final class Node {
        final String id,path,parent,resource,clazz,text,description;
        final boolean visible,enabled,clickable,editable,password,scrollable,selected,checkable,checked;
        final int window,left,top,right,bottom,children;
        final Set<Integer> actions=new HashSet<>();
        Node(JSONObject n,int expectedWindow)throws Exception {
            id=n.getString("id");path=n.getString("path");parent=n.getString("parent");
            resource=n.getString("resource");clazz=n.getString("class");text=n.getString("text");description=n.getString("description");
            visible=n.getBoolean("visible");enabled=n.getBoolean("enabled");clickable=n.getBoolean("clickable");
            editable=n.getBoolean("editable");password=n.getBoolean("password");scrollable=n.getBoolean("scrollable");
            selected=n.getBoolean("selected");checkable=n.getBoolean("checkable");checked=n.getBoolean("checked");
            window=n.getInt("window");children=n.getInt("children");JSONArray b=n.getJSONArray("bounds");
            need(b.length()==4,"NODE_BOUNDS");left=b.getInt(0);top=b.getInt(1);right=b.getInt(2);bottom=b.getInt(3);
            need(id.matches("n[0-9]{1,4}")&&path.matches("0(?:/(?:0|[1-9][0-9]{0,5})){0,127}")
                    &&window==expectedWindow&&text.length()<=32768&&description.length()<=32768,"NODE_IDENTITY");
            JSONArray a=n.getJSONArray("actions");for(int i=0;i<a.length();i++)actions.add(a.getInt(i));
        }
        boolean usable(){return visible&&enabled&&!password&&left>=0&&top>=0&&right>left&&bottom>top;}
        boolean click(){return usable()&&clickable&&!editable&&actions.contains(16);}
        boolean within(Node ancestor){return usable()&&ancestor!=null&&ancestor.usable()&&path.startsWith(ancestor.path+"/")
                &&left>=ancestor.left&&top>=ancestor.top&&right<=ancestor.right&&bottom<=ancestor.bottom;}
        JSONObject fact(String property)throws Exception {
            String raw="text".equals(property)?text:"description".equals(property)?description:null;need(raw!=null,"FACT_PROPERTY");
            return new JSONObject().put("node_id",id).put("node_path",path).put("resource",resource).put("class",clazz)
                    .put("property",property).put("raw",raw).put("bounds",new JSONArray(new int[]{left,top,right,bottom}))
                    .put("selected",selected).put("checkable",checkable).put("checked",checked)
                    .put("source","literal_accessibility_node_fields");
        }
    }

    static final class Tree {
        final List<Node> nodes=new ArrayList<>();final Map<String,Node> byId=new HashMap<>(),byPath=new HashMap<>();
        Tree(JSONArray actual,int window)throws Exception {
            need(actual!=null&&actual.length()>0&&actual.length()<=512,"COMPLETE_BOUNDED_NODE_ROWS");
            for(int i=0;i<actual.length();i++){
                Node n=new Node(actual.getJSONObject(i),window);need(byId.put(n.id,n)==null&&byPath.put(n.path,n)==null,"DUPLICATE_NODE");nodes.add(n);
            }
            for(Node n:nodes)if(!"0".equals(n.path)){
                Node p=byId.get(n.parent);need(p!=null&&p.path.equals(parent(n.path)),"LITERAL_PARENT_MISMATCH");
            }
        }
        Node id(String resource){Node found=null;for(Node n:nodes)if(resource.equals(n.resource)){
            need(found==null&&n.usable(),"UNIQUE_USABLE_RESOURCE:"+resource);found=n;}need(found!=null,"MISSING_RESOURCE:"+resource);return found;}
        Node role(String role){Node n=id(role);need(role.equals(n.description),"ROLE_LITERAL_MISMATCH");return n;}
        boolean has(String resource){for(Node n:nodes)if(resource.equals(n.resource))return true;return false;}
        Node description(String value,String clazz){Node found=null;for(Node n:nodes)if(value.equals(n.description)&&clazz.equals(n.clazz)){
            need(found==null&&n.usable(),"UNIQUE_USABLE_DESCRIPTION");found=n;}need(found!=null,"MISSING_DESCRIPTION:"+value);return found;}
        String parentClass(Node n){Node p=byId.get(n.parent);return p==null?"":p.clazz;}
        Node path(String path){Node n=byPath.get(path);need(n!=null&&n.usable(),"USABLE_LAYOUT_PATH");return n;}
    }

    static final class Form {
        final Node from,to,date,adults,children,infants,query,trip,economy;
        final String scope,suffix;final int month,day;
        Form(Tree t)throws Exception {
            from=t.id(PREFIX+"tv_depart_city");to=t.id(PREFIX+"tv_arrival_city");date=t.id(PREFIX+"tv_depart_date");
            adults=t.id(PREFIX+"tv_adult_count");children=t.id(PREFIX+"tv_child_count");infants=t.id(PREFIX+"tv_baby_count");query=t.id(PREFIX+"bt_submit_inquire");
            need(query.click()&&"查 询".equals(query.text)&&date.click(),"REAL_QUERY_AND_DATE_CONTROLS");
            scope=parent(parent(query.path));for(Node n:Arrays.asList(from,to,date,adults,children,infants))need(n.path.startsWith(scope+"/"),"SAME_FORM_FIELDS");
            trip=t.description("单程","android.widget.LinearLayout");Node round=t.description("往返","android.widget.LinearLayout"),multi=t.description("多程","android.widget.LinearLayout");
            need(trip.selected&&!round.selected&&!multi.selected&&parent(trip.path).equals(parent(round.path))
                    &&parent(trip.path).equals(parent(multi.path))&&trip.path.startsWith(parent(scope)+"/"),"OBSERVED_SINGLE_TRIP");
            economy=t.description("经济舱","android.widget.LinearLayout");need(economy.selected&&economy.path.startsWith(scope+"/"),"OBSERVED_ECONOMY");
            Matcher m=FORM_DATE.matcher(date.text);need(m.matches(),"LITERAL_FORM_DATE");month=Integer.parseInt(m.group(1));day=Integer.parseInt(m.group(2));suffix=m.group(3);LocalDate.of(2000,month,day);
        }
        boolean matches(String requestedFrom,String requestedTo,LocalDate requestedDate){return from.text.equals(requestedFrom)&&to.text.equals(requestedTo)
                &&"1成人".equals(adults.text)&&"0儿童".equals(children.text)&&"0婴儿".equals(infants.text)
                &&requestedDate!=null&&requestedDate.getMonthValue()==month&&requestedDate.getDayOfMonth()==day;}
        boolean sameValues(Form other){return other!=null&&from.text.equals(other.from.text)&&to.text.equals(other.to.text)&&date.text.equals(other.date.text)
                &&adults.text.equals(other.adults.text)&&children.text.equals(other.children.text)&&infants.text.equals(other.infants.text)
                &&trip.selected==other.trip.selected&&economy.selected==other.economy.selected;}
        LocalDate relativeDate(LocalDate actualPhoneDate){
            if(actualPhoneDate==null)return null;int offset="今天".equals(suffix)?0:"明天".equals(suffix)?1:"后天".equals(suffix)?2:-1;
            if(offset<0)return null;LocalDate d=actualPhoneDate.plusDays(offset);return d.getMonthValue()==month&&d.getDayOfMonth()==day?d:null;
        }
        JSONObject facts()throws Exception {
            return new JSONObject().put("same_form_path",scope).put("from",from.fact("text")).put("to",to.fact("text"))
                    .put("departure_date",date.fact("text")).put("adults",adults.fact("text")).put("children",children.fact("text"))
                    .put("infants",infants.fact("text")).put("trip",trip.fact("description")).put("cabin",economy.fact("description"))
                    .put("query_control",query.fact("text")).put("year_observed_in_form",false);
        }
    }

    static final class Calendar {
        final List<Node> allHeaders;final Set<String> yearSources=new HashSet<>();final String layout;
        Calendar(Tree t)throws Exception {
            Node list=t.id(PREFIX+"calendar_list");need("android.widget.ListView".equals(list.clazz)&&list.scrollable&&!list.editable
                    &&"android.widget.FrameLayout".equals(t.parentClass(list)),"CALENDAR_LIST");
            List<Node> months=new ArrayList<>();for(Node n:t.nodes)if((PREFIX+"calendar_month_title_left_tv").equals(n.resource)){
                need(n.usable()&&"android.widget.TextView".equals(n.clazz)&&!n.editable&&!n.clickable&&!n.scrollable
                        &&!n.checkable&&!n.checked&&!n.selected&&n.description.isEmpty(),"LITERAL_MONTH_TITLE");month(n);months.add(n);}
            need(!months.isEmpty()&&months.size()<=6,"BOUNDED_CALENDAR_HEADERS");allHeaders=Collections.unmodifiableList(months);
            boolean viewport=false;for(Node n:t.nodes)if((PREFIX+"calendar_month_title_layout").equals(n.resource)
                    &&"android.widget.FrameLayout".equals(n.clazz)&&parent(n.path).equals(parent(list.path)))viewport=true;
            if(viewport){viewport(t,list,months);layout="same_list_viewport_titles";return;}
            String stickyPath=parent(list.path)+"/1/0/0";Node sticky=null;List<Node> content=new ArrayList<>();
            for(Node n:months)if(n.path.equals(stickyPath))sticky=n;else{
                need(n.within(list)&&n.path.substring(list.path.length()+1).matches("(?:0|[1-9][0-9]{0,5})/0/0")
                        &&"android.widget.LinearLayout".equals(t.parentClass(n)),"CONTENT_MONTH_TOPOLOGY");content.add(n);}
            content.sort(Comparator.comparingInt(n->n.top));
            need(!content.isEmpty()&&content.size()<=4,"CONTENT_MONTH_COUNT");
            if(sticky!=null){
                Node first=content.get(0);need(content.size()>=2&&first.path.equals(list.path+"/0/0/0")&&first.text.equals(sticky.text)
                        &&first.left==sticky.left&&first.right==sticky.right&&first.top==list.top&&first.bottom<=sticky.top
                        &&first.bottom-first.top<sticky.bottom-sticky.top&&sticky.left>=list.left&&sticky.right<=list.right
                        &&sticky.top>=list.top&&sticky.bottom<=list.bottom&&sticky.bottom<content.get(1).top,"STICKY_MONTH_PAIR");
                yearSources.add(sticky.id);layout="same_list_sticky_pair";
            }else{need(content.size()<=3,"LEGACY_CALENDAR_COUNT");layout="same_list_consecutive_headers";}
            Node previous=null;for(Node n:content){if(previous!=null)need(month(previous).plusMonths(1).equals(month(n))&&previous.bottom<n.top,"CONSECUTIVE_CALENDAR_MONTHS");
                if(sticky==null||n!=content.get(0))yearSources.add(n.id);previous=n;}
        }
        private void viewport(Tree t,Node list,List<Node> months)throws Exception {
            int layoutCount=0;for(Node n:t.nodes)if((PREFIX+"calendar_month_title_layout").equals(n.resource))layoutCount++;
            need(layoutCount==months.size()&&!list.clickable,"COMPLETE_VIEWPORT_LAYOUT_MEMBERS");
            int slot=Integer.parseInt(list.path.substring(list.path.lastIndexOf('/')+1));
            Node sibling=t.path(parent(list.path)+"/"+(slot+1));layoutNode(t,sibling,"android.widget.FrameLayout");
            need(sibling.left==list.left&&sibling.right==list.right&&sibling.top==list.top&&sibling.bottom<list.bottom,"SIBLING_TITLE_LAYOUT");
            Node title=t.path(sibling.path+"/0");need(months.contains(title)&&title.within(sibling)&&"android.widget.FrameLayout".equals(t.parentClass(title)),"SIBLING_TITLE");
            int height=title.bottom-title.top,layoutHeight=sibling.bottom-sibling.top,above=title.top-sibling.top,below=sibling.bottom-title.bottom;
            need(above>0&&below>0,"COMPLETE_SIBLING_TITLE");
            Node first=t.path(list.path+"/0");need(first.within(list)&&"android.widget.ListView".equals(t.parentClass(first))&&first.click()
                    &&!first.scrollable&&first.top==list.top&&first.bottom==sibling.bottom&&first.left>list.left&&first.right<list.right
                    &&first.left-list.left==list.right-first.right,"ALIGNED_FIRST_CONTENT_ROW");
            List<Node> ordered=new ArrayList<>(months);
            if((PREFIX+"calendar_month_title_layout").equals(first.resource)){
                layoutNode(t,first,"android.widget.ListView");Node repeated=t.path(first.path+"/0");
                need(months.contains(repeated)&&repeated.text.equals(title.text)&&repeated.left==title.left&&repeated.right==title.right
                        &&repeated.top==title.top&&repeated.bottom==title.bottom,"REPEATED_VIEWPORT_TITLE");ordered.remove(repeated);
            }else need("android.view.View".equals(first.clazz)&&first.resource.isEmpty()&&first.text.isEmpty()&&first.description.isEmpty(),"ANONYMOUS_VIEWPORT_ROW");
            ordered.sort(Comparator.comparingInt(n->n.top));need(ordered.size()>=2&&ordered.get(0)==title,"VIEWPORT_HEADER_SEQUENCE");
            int lastBottom=sibling.bottom,lastRow=0;LocalDate previous=null;Set<Integer> monthsSeen=new HashSet<>();
            for(int i=0;i<ordered.size();i++){
                Node n=ordered.get(i);LocalDate m=month(n);need(monthsSeen.add(m.getMonthValue())&&"android.widget.FrameLayout".equals(t.parentClass(n)),"UNIQUE_MONTH_NUMBER");
                if(previous!=null)need(previous.plusMonths(1).equals(m),"CONSECUTIVE_VIEWPORT_MONTHS");boolean complete=true;
                if(i>0){need(n.path.startsWith(list.path+"/")&&n.path.substring(list.path.length()+1).matches("(?:0|[1-9][0-9]{0,5})/0"),"VIEWPORT_CONTENT_PATH");
                    Node layout=t.path(parent(n.path));layoutNode(t,layout,"android.widget.ListView");int row=Integer.parseInt(layout.path.substring(list.path.length()+1));
                    need(row>lastRow&&layout.within(list)&&n.within(layout)&&layout.left==first.left&&layout.right==first.right
                            &&layout.top>lastBottom&&n.left==title.left&&n.top-layout.top==above,"ORDERED_VIEWPORT_GEOMETRY");
                    complete=layout.bottom-layout.top==layoutHeight&&n.bottom-n.top==height&&layout.bottom-n.bottom==below;
                    if(!complete)need(i==ordered.size()-1&&layout.bottom==list.bottom&&n.bottom==list.bottom
                            &&layout.bottom-layout.top<layoutHeight&&n.bottom-n.top<height,"ONLY_FINAL_TITLE_CLIPPED");
                    lastRow=row;lastBottom=layout.bottom;
                }
                if(complete)yearSources.add(n.id);previous=m;
            }
        }
        LocalDate dateFor(Form form){LocalDate found=null;for(Node n:allHeaders)if(yearSources.contains(n.id)){
            LocalDate m=month(n);if(m.getMonthValue()==form.month){LocalDate value=LocalDate.of(m.getYear(),form.month,form.day);
                if(found!=null&&!found.equals(value))return null;found=value;}}
            return found;
        }
        JSONObject facts()throws Exception {JSONArray rows=new JSONArray();for(Node n:allHeaders)rows.put(n.fact("text").put("usable_year_source",yearSources.contains(n.id)));
            return new JSONObject().put("layout",layout).put("observed_headers",rows).put("day_cells_or_selected_day_inferred",false);}
    }

    static final class DateCell {final Node control,date;final int month,day;final boolean full;
        DateCell(Node control,Node date){this.control=control;this.date=date;full=date.text.matches("[0-9]{2}-[0-9]{2}");
            if(full){month=Integer.parseInt(date.text.substring(0,2));day=Integer.parseInt(date.text.substring(3));LocalDate.of(2000,month,day);}
            else{need(date.text.matches("0?[1-9]|[12][0-9]|3[01]"),"LITERAL_STRIP_DAY");month=0;day=Integer.parseInt(date.text);}}
    }

    static final class Quote {
        final String number,amount;final Node wrapper,header,depart,arrive,departureAirport,arrivalAirport,carrier,cabin,price,currency;
        final List<Node> tags=new ArrayList<>(),taxLabels=new ArrayList<>();String taxStatus="not_stated_in_observed_card";
        Quote(Tree t,Node root,Node header,String number)throws Exception {
            this.number=number;this.header=header;need(header.click(),"ACTUAL_FLIGHT_HEADER");Node selected=null;
            for(Node n:t.nodes)if("S_FLT_N_List_Flight_Label_Infor_Actual_Total".equals(n.resource)&&n.resource.equals(n.description)
                    &&n.within(root)&&header.within(n)&&(selected==null||n.path.length()>selected.path.length()))selected=n;
            need(selected!=null,"COMPLETE_SAME_CARD_WRAPPER");wrapper=selected;int count=0;
            for(Node n:t.nodes)if(n.within(wrapper)&&CARD.matcher(n.description).matches()&&n.resource.equals(n.description))count++;
            need(count==1,"ONE_FLIGHT_PER_WRAPPER");String role="第"+number+"航班";
            depart=card(t,header,role+"出发时间");arrive=card(t,header,role+"到达时间");
            departureAirport=card(t,header,role+"出发机场+航站楼");arrivalAirport=card(t,header,role+"到达机场+航站楼");
            carrier=card(t,header,role+"航司信息");cabin=card(t,header,role+"舱等信息");price=card(t,header,role+"价格");
            need(depart.text.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]")&&arrive.text.matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]"),"LITERAL_FLIGHT_TIMES");
            need(airport(departureAirport.text)&&airport(arrivalAirport.text),"LITERAL_AIRPORT_LABELS");
            need(carrier.text.matches("[\\p{IsHan}A-Za-z· ]{2,40} "+Pattern.quote(number))&&cabin.text.matches("经济舱(?:[1-9](?:\\.[0-9])?折)?"),"SAME_FLIGHT_CARRIER_AND_ECONOMY");
            Matcher amountMatch=AMOUNT.matcher(price.text);need(amountMatch.matches(),"EXACT_CARD_PRICE");amount=new BigDecimal(amountMatch.group(1)).toPlainString();
            Node symbol=null;for(Node n:t.nodes)if(n.within(header)&&parent(n.path).equals(parent(price.path))&&"¥".equals(n.text)){
                need(symbol==null,"UNIQUE_SAME_PRICE_CURRENCY");symbol=n;}need(symbol!=null,"SAME_PRICE_RMB_SYMBOL");currency=symbol;
            String classification=null;
            for(Node n:t.nodes)if(n.within(wrapper)){
                need(!n.text.contains("…")&&!n.description.contains("…"),"TRUNCATED_CARD");
                need(!n.text.matches(".*(?:新会员|新客|周岁|学生|家庭出行|亲子|儿童专享|婴儿专享|领券|券后|补贴后).*"),"CONDITIONAL_CARD_FARE");
                if(n.resource.startsWith(role+"价格标签")||n.description.startsWith(role+"价格标签"))need(n.text.isEmpty(),"PROMOTIONAL_CARD_LABEL");
                need(!(n.description.startsWith(role)&&n.text.matches(".*(?:次日|后天|跨天|中转|经停).*")),"UNSUPPORTED_DATE_OFFSET_OR_CONNECTION");
                if(!n.text.isEmpty()&&n.description.startsWith(role+"未展开的"))tags.add(n);
                // A tax assertion applies only when a complete literal label is
                // in the very same price block. Unrelated page/footer copy never
                // changes the card's displayed-price classification.
                if(n.usable()&&!n.editable&&!n.clickable&&parent(n.path).equals(parent(price.path))){
                    String status="含税价".equals(n.text)||"含税总价".equals(n.text)?"explicitly_labelled_tax_inclusive":
                            "票面价".equals(n.text)?"explicitly_labelled_base_fare":"未含税费".equals(n.text)||"不含税费".equals(n.text)?"explicitly_excludes_tax_and_fees":null;
                    if(status!=null){need(classification==null||classification.equals(status),"CONFLICTING_PRICE_TAX_LABELS");classification=status;taxLabels.add(n);}
                }
            }
            if(classification!=null)taxStatus=classification;
        }
        JSONObject facts()throws Exception {
            JSONArray tagRows=new JSONArray(),taxRows=new JSONArray();for(Node n:tags)tagRows.put(n.fact("text"));for(Node n:taxLabels)taxRows.put(n.fact("text"));
            return new JSONObject().put("flight_number",number).put("departure_time",depart.text).put("arrival_time",arrive.text)
                    .put("departure_airport_label",departureAirport.text).put("arrival_airport_label",arrivalAirport.text)
                    .put("carrier_label",carrier.text).put("cabin_label",cabin.text).put("currency","CNY").put("displayed_amount_decimal",amount)
                    .put("tax_and_fee_status",taxStatus).put("tax_source_labels",taxRows).put("display_tags",tagRows)
                    .put("same_card_path",wrapper.path).put("flight_header",header.fact("description"))
                    .put("departure_time_source",depart.fact("text")).put("arrival_time_source",arrive.fact("text"))
                    .put("departure_airport_source",departureAirport.fact("text")).put("arrival_airport_source",arrivalAirport.fact("text"))
                    .put("carrier_source",carrier.fact("text")).put("cabin_source",cabin.fact("text")).put("price_source",price.fact("text"))
                    .put("currency_source",currency.fact("text")).put("operating_carrier_inferred",false)
                    .put("availability_or_checkout_price_verified",false).put("tax_amount_calculated",false).put("all_flights_lowest_claimed",false);
        }
    }

    static final class Page {
        String phase=UNAVAILABLE,reason="UNRECOGNIZED_LAYOUT";Tree tree;Form form;Calendar calendar;Node root,from,to;
        final List<DateCell> dates=new ArrayList<>();final List<Quote> quotes=new ArrayList<>();final JSONArray rejectedCards=new JSONArray();
        boolean requestedDate(LocalDate queryDate){
            if(queryDate==null||!RESULTS.equals(phase)||dates.size()<3)return false;int anchor=-1;
            for(int i=0;i<dates.size();i++)if(dates.get(i).full){if(anchor>=0)return false;anchor=i;}
            if(anchor<0)return false;DateCell selected=dates.get(anchor);
            if(selected.month!=queryDate.getMonthValue()||selected.day!=queryDate.getDayOfMonth())return false;
            for(int i=0;i<dates.size();i++)if(dates.get(i).day!=queryDate.plusDays(i-anchor).getDayOfMonth())return false;
            return true;
        }
        JSONObject dateFacts()throws Exception {JSONArray cells=new JSONArray();for(DateCell d:dates)cells.put(new JSONObject()
                .put("control",d.control.fact("description")).put("date",d.date.fact("text")).put("full_month_day",d.full));
            return new JSONObject().put("cells",cells).put("relative_role_name_used_as_selection",false).put("year_observed_in_strip",false);}
    }


    /** This exact invisible header leaf is present in the complete result shell.
     * It is not an active overlay. Other hidden/visible overlay shapes keep the
     * original rejection. No visibility fact grants input authority. */
    static boolean hiddenResultSearchPlaceholder(Tree t){
        try{
            Node hidden=null;
            for(Node n:t.nodes)if("列表页头部重新搜索".equals(n.resource)){
                if(hidden!=null)return false;hidden=n;
            }
            if(hidden==null||hidden.visible||!hidden.enabled||hidden.clickable||hidden.editable||hidden.password
                    ||hidden.scrollable||hidden.selected||hidden.checkable||hidden.checked||hidden.children!=0
                    ||!"android.widget.TextView".equals(hidden.clazz)||!"重新搜索".equals(hidden.text)
                    ||!"列表页头部重新搜索".equals(hidden.description)||hidden.actions.contains(16))return false;
            for(int action:hidden.actions)if(!Arrays.asList(4,8,64,256,512,131072,16908342).contains(action))return false;
            Node root=t.role("单程列表页"),header=t.role("list_header_search_box");
            Node from=t.role("列表页头部出发城市"),to=t.role("列表页头部到达城市");
            Node info=t.byPath.get(header.path+"/0");
            return "android.view.ViewGroup".equals(root.clazz)&&"android.view.ViewGroup".equals(header.clazz)
                    &&header.click()&&header.within(root)&&header.children==2
                    &&hidden.parent.equals(header.id)&&hidden.path.equals(header.path+"/1")
                    &&hidden.left>=header.left&&hidden.top>=header.top&&hidden.right<=header.right
                    &&hidden.bottom<=header.bottom&&hidden.right>hidden.left&&hidden.bottom>hidden.top
                    &&info!=null&&info.within(header)&&"android.view.ViewGroup".equals(info.clazz)&&info.children==4
                    &&("头部信息:"+from.text+"到"+to.text).equals(info.resource)&&info.resource.equals(info.description)
                    &&from.path.equals(info.path+"/0")&&to.path.equals(info.path+"/2")
                    &&from.within(info)&&to.within(info)&&!from.text.isEmpty()&&!to.text.isEmpty();
        }catch(Exception unsupported){return false;}
    }

    /** A complete, literal loading shell, not a result or price proof.
     * Header/date controls remain ordinary controls; no click is admitted here. */
    static boolean resultsLoading(Page p){
        try{
            if(p==null||!RESULTS.equals(p.phase)||!p.quotes.isEmpty()||p.rejectedCards.length()!=0
                    ||!hiddenResultSearchPlaceholder(p.tree))return false;
            Tree t=p.tree;Node root=p.root,outer=t.path("0");
            if(!"0/0".equals(root.path)||root.children!=6||outer.children!=1
                    ||!"android.widget.FrameLayout".equals(outer.clazz)||!root.within(outer))return false;
            Node strip=t.path(root.path+"/0"),fade=t.path(root.path+"/1"),calendar=t.path(root.path+"/2");
            Node back=t.path(root.path+"/3"),header=t.path(root.path+"/4"),loading=t.path(root.path+"/5");
            if(!"android.widget.HorizontalScrollView".equals(strip.clazz)||!strip.scrollable||strip.clickable
                    ||!strip.resource.isEmpty()||!strip.text.isEmpty()||!strip.description.isEmpty()
                    ||strip.children!=p.dates.size()||!"android.widget.ImageView".equals(fade.clazz)
                    ||fade.children!=0||!fade.resource.isEmpty()||!fade.text.isEmpty()||!fade.description.isEmpty()
                    ||!"android.view.ViewGroup".equals(calendar.clazz)||!calendar.click()||calendar.children!=2
                    ||!"低价日历, 低价日历箭头".equals(calendar.description)
                    ||!"列表页左上角返回箭头".equals(back.resource)||!back.resource.equals(back.description)
                    ||!back.click()||back.children!=2
                    ||!"list_header_search_box".equals(header.resource)||!header.resource.equals(header.description)
                    ||!header.click()||header.children!=2
                    ||!"android.widget.TextView".equals(loading.clazz)||!loading.within(root)||loading.children!=0
                    ||!loading.resource.isEmpty()||!loading.description.isEmpty()
                    ||!"正在为您搜索全网低价航班".equals(loading.text)||loading.clickable||loading.scrollable
                    ||loading.top<strip.bottom||t.nodes.size()!=18+4*p.dates.size())return false;
            Set<String> clicks=new HashSet<>(Arrays.asList(calendar.id,back.id,header.id));
            for(DateCell cell:p.dates){
                Node control=cell.control;
                if(!parent(control.path).equals(strip.path)||control.children!=3
                        ||!cell.date.path.equals(control.path+"/1"))return false;
                clicks.add(control.id);
            }
            for(Node n:t.nodes){
                if(n.editable||n.password||n.selected||n.checkable||n.checked
                        ||n.scrollable&&n!=strip||n.clickable&&!clicks.contains(n.id))return false;
                if(n.children<0||n.children>512)return false;
                for(int i=0;i<n.children;i++)if(!t.byPath.containsKey(n.path+"/"+i))return false;
                if(!"0".equals(n.path)){
                    Node parent=t.byId.get(n.parent);int index=Integer.parseInt(n.path.substring(n.path.lastIndexOf('/')+1));
                    if(parent==null||index>=parent.children)return false;
                }else if(!n.parent.isEmpty())return false;
                if(n==outer||n==root||n==loading)continue;
                boolean headerMember=false;
                for(Node branch:Arrays.asList(strip,fade,calendar,back,header))
                    if(n==branch||n.path.startsWith(branch.path+"/"))headerMember=true;
                if(!headerMember)return false;
            }
            return true;
        }catch(Exception unsupported){return false;}
    }

    static Page inspect(JSONArray actualNodes,int window){
        Page p=new Page();try{
            Tree t=new Tree(actualNodes,window);p.tree=t;
            for(String overlay:Arrays.asList("列表页头部重新搜索","单程TripSwitcherCity","单程TripSwitcherDate",PREFIX+"sdk_dis_ad_close",
                    PREFIX+"common_boot_permission_content_tv"))if(t.has(overlay)
                    &&!("列表页头部重新搜索".equals(overlay)&&hiddenResultSearchPlaceholder(t))){p.reason="OVERLAY_OR_PROMOTION";return p;}
            if(t.has(PREFIX+"bt_submit_inquire")){p.form=new Form(t);p.phase=FORM;p.reason=null;return p;}
            if(t.has(PREFIX+"calendar_month_title_left_tv")){p.calendar=new Calendar(t);p.phase=CALENDAR;p.reason=null;return p;}
            if(!t.has("单程列表页"))return p;
            p.root=t.role("单程列表页");p.from=t.role("列表页头部出发城市");p.to=t.role("列表页头部到达城市");
            need(p.from.within(p.root)&&p.to.within(p.root),"SAME_RESULT_ROUTE_HEADERS");String commonParent=null;Set<String> controls=new HashSet<>();int full=0;
            for(Node leaf:t.nodes)if(DATE_IDS.contains(leaf.resource)&&leaf.resource.equals(leaf.description)&&leaf.within(p.root)){
                Node control=null;for(Node n:t.nodes)if(DATE_CONTROLS.contains(n.description)&&n.click()&&leaf.within(n)
                        &&(control==null||n.path.length()>control.path.length()))control=n;
                need(control!=null&&controls.add(control.id),"UNIQUE_DATE_CONTROL");String parent=parent(control.path);
                if(commonParent==null)commonParent=parent;else need(commonParent.equals(parent),"SAME_DATE_STRIP");
                DateCell cell=new DateCell(control,leaf);p.dates.add(cell);if(cell.full)full++;
            }
            need(p.dates.size()>=3&&p.dates.size()<=8&&full==1,"BOUNDED_SINGLE_FULL_DATE_STRIP");
            p.dates.sort(Comparator.comparingInt(c->c.control.left));for(int i=1;i<p.dates.size();i++){
                Node a=p.dates.get(i-1).control,b=p.dates.get(i).control;need(a.right<=b.left&&a.top==b.top&&a.bottom==b.bottom,"ORDERED_DATE_STRIP");}
            List<Node> headers=new ArrayList<>();for(Node n:t.nodes)if(CARD.matcher(n.description).matches()&&n.resource.equals(n.description)&&n.within(p.root))headers.add(n);
            headers.sort(Comparator.comparingInt((Node n)->n.top).thenComparingInt(n->n.left));Set<String> numbers=new HashSet<>();
            for(Node header:headers){Matcher m=CARD.matcher(header.description);m.matches();String number=m.group(1);
                try{need(numbers.add(number),"DUPLICATE_VISIBLE_FLIGHT");p.quotes.add(new Quote(t,p.root,header,number));}
                catch(IllegalArgumentException rejected){p.rejectedCards.put(new JSONObject().put("flight_number",number).put("header",header.fact("description")).put("reason",rejected.getMessage()));}}
            p.phase=RESULTS;p.reason=p.quotes.isEmpty()?"NO_COMPLETE_VISIBLE_CARD":null;
        }catch(Exception rejected){p.phase=UNAVAILABLE;p.reason=rejected.getMessage()==null?rejected.getClass().getSimpleName():rejected.getMessage();}
        return p;
    }
    private static Node card(Tree t,Node header,String role){Node found=null;for(Node n:t.nodes)if(role.equals(n.resource)&&role.equals(n.description)&&n.within(header)){
        need(found==null&&!n.editable,"UNIQUE_LITERAL_CARD_FIELD");found=n;}need(found!=null,"MISSING_CARD_FIELD:"+role);return found;}
    private static boolean airport(String value){return value!=null&&value.length()<=80&&value.matches("[\\p{IsHan}A-Za-z0-9 ·()（）-]{2,80}");}
    private static void layoutNode(Tree t,Node n,String parentClass){need((PREFIX+"calendar_month_title_layout").equals(n.resource)
            &&"android.widget.FrameLayout".equals(n.clazz)&&parentClass.equals(t.parentClass(n))&&n.click()&&!n.scrollable
            &&n.text.isEmpty()&&n.description.isEmpty()&&!n.selected&&!n.checkable&&!n.checked,"MONTH_LAYOUT");}
    private static LocalDate month(Node n){Matcher m=MONTH.matcher(n.text);need(m.matches(),"FULL_CALENDAR_MONTH_LITERAL");return LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),1);}
    static String parent(String path){need(path!=null&&path.lastIndexOf('/')>=0,"ACTUAL_PARENT_PATH");return path.substring(0,path.lastIndexOf('/'));}
    static void need(boolean condition,String reason){if(!condition)throw new IllegalArgumentException(reason);}
}
