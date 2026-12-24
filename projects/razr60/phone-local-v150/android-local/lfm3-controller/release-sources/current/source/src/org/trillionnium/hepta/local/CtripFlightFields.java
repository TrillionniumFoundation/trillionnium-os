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
            need(n.opt("visible") instanceof Boolean,"NODE_VISIBILITY_TYPE");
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
        boolean hasVisible(String resource){for(Node n:nodes)if(resource.equals(n.resource)&&n.visible)return true;return false;}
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
        /** Read-only pending content, never a result or input grant. The route
         * and date strip must first pass the unchanged result-page mapper. */
        boolean loadingResults(){
            if(!RESULTS.equals(phase)||tree==null||root==null||!quotes.isEmpty()||rejectedCards.length()!=0
                    ||!tree.byPath.containsKey("0"))return false;
            Node indicator=null;
            for(Node n:tree.nodes){
                if(n.children<0||n.children>512)return false;
                if("0".equals(n.path)){if(!n.parent.isEmpty())return false;}
                else{
                    Node parent=tree.byId.get(n.parent);
                    int slot=Integer.parseInt(n.path.substring(n.path.lastIndexOf('/')+1));
                    if(parent==null||slot>=parent.children)return false;
                }
                for(int i=0;i<n.children;i++)if(!tree.byPath.containsKey(n.path+"/"+i))return false;
                if(n.visible&&(n.editable||n.password))return false;
                if(!n.visible||!"正在为您搜索全网低价航班".equals(n.text))continue;
                if(indicator!=null||!n.within(root)||!root.id.equals(n.parent)
                        ||!"android.widget.TextView".equals(n.clazz)||!n.resource.isEmpty()||!n.description.isEmpty()
                        ||n.children!=0||n.clickable||n.editable||n.password||n.scrollable||n.selected||n.checkable||n.checked
                        ||n.actions.contains(16)||n.actions.contains(32)||n.actions.contains(2097152))return false;
                indicator=n;
            }
            return indicator!=null||emptyResultShell();
        }
        /** The observed empty list shell is pending content, not proof that a
         * network request is loading or that there are no flights. It only
         * withholds a model frame inside the existing bounded read-only settle.
         * Progress still requires a live accepted same-owner/route/date query. */
        private boolean emptyResultShell(){
            if(!"0/0".equals(root.path)||tree.nodes.size()!=18+4*dates.size())return false;
            if(!shellNode("0","android.widget.FrameLayout","","","",1,true,false,false)
                    ||!shellNode("0/0","android.view.ViewGroup","单程列表页","单程列表页","",6,true,false,false)
                    ||!shellNode("0/0/0","android.widget.HorizontalScrollView","","","",dates.size(),true,false,true)
                    ||!shellNode("0/0/1","android.widget.ImageView","","","",0,true,false,false)
                    ||!shellNode("0/0/2","android.view.ViewGroup","","低价日历, 低价日历箭头","",2,true,true,false)
                    ||!shellNode("0/0/2/0","android.widget.TextView","低价日历","低价日历",null,0,true,false,false)
                    ||!shellNode("0/0/2/1","android.widget.TextView","低价日历箭头","低价日历箭头",null,0,true,false,false)
                    ||!shellNode("0/0/3","android.view.ViewGroup","列表页左上角返回箭头","列表页左上角返回箭头","",2,true,true,false)
                    ||!shellNode("0/0/3/0","android.widget.TextView","","",null,0,true,false,false)
                    ||!shellNode("0/0/3/1","android.widget.TextView","","",null,0,false,false,false)
                    ||!shellNode("0/0/4","android.view.ViewGroup","list_header_search_box","list_header_search_box","",2,true,true,false)
                    ||!shellNode("0/0/4/0","android.view.ViewGroup","头部信息:"+from.text+"到"+to.text,
                            "头部信息:"+from.text+"到"+to.text,"",4,true,false,false)
                    ||!shellNode("0/0/4/0/0","android.widget.TextView","列表页头部出发城市","列表页头部出发城市",from.text,0,true,false,false)
                    ||!shellNode("0/0/4/0/1","android.view.ViewGroup","列表页头部单向箭头","列表页头部单向箭头","",0,true,false,false)
                    ||!shellNode("0/0/4/0/2","android.widget.TextView","列表页头部到达城市","列表页头部到达城市",to.text,0,true,false,false)
                    ||!shellNode("0/0/4/0/3","android.widget.TextView","","",null,0,true,false,false)
                    ||!shellNode("0/0/4/1","android.widget.TextView","列表页头部重新搜索","列表页头部重新搜索","重新搜索",0,false,false,false)
                    ||!shellNode("0/0/5","android.widget.TextView","","","机票价格非固定，会实时变动哦",0,true,false,false))return false;
            for(int i=0;i<dates.size();i++){
                DateCell d=dates.get(i);String path="0/0/0/"+i;
                String prefix="前一天时间".equals(d.control.description)?"前一天":
                        "当天时间".equals(d.control.description)?"当天":"后一天时间".equals(d.control.description)?"后一天":"";
                Node week=tree.byPath.get(path+"/0"),price=tree.byPath.get(path+"/2");
                if(!path.equals(d.control.path)||!(path+"/1").equals(d.date.path)||week==null||price==null
                        ||!week.text.matches("周[一二三四五六日天]")||!price.text.matches("[¥￥][0-9]{1,7}(?:\\.[0-9]{1,2})? *")
                        ||!shellNode(path,"android.view.ViewGroup",prefix.isEmpty()?"":prefix+"时间",
                                prefix.isEmpty()?"星期, 日期, 最低价":prefix+"时间","",3,true,true,false)
                        ||!shellNode(path+"/0","android.widget.TextView",prefix+"星期",prefix+"星期",week.text,0,true,false,false)
                        ||!shellNode(path+"/1","android.widget.TextView",prefix+"日期",prefix+"日期",d.date.text,0,true,false,false)
                        ||!shellNode(path+"/2","android.widget.TextView",prefix+"最低价",prefix+"最低价",price.text,0,true,false,false))return false;
            }
            return true;
        }
        private boolean shellNode(String path,String clazz,String resource,String description,String text,
                int children,boolean visible,boolean clickable,boolean scrollable){
            Node n=tree.byPath.get(path);
            if(n==null||!clazz.equals(n.clazz)||!resource.equals(n.resource)||!description.equals(n.description)
                    ||n.children!=children||n.visible!=visible||!n.enabled||n.clickable!=clickable||n.scrollable!=scrollable
                    ||n.editable||n.password||n.selected||n.checkable||n.checked
                    ||n.actions.contains(16)!=clickable||n.actions.contains(32)||n.actions.contains(2097152)
                    ||!scrollable&&(n.actions.contains(4096)||n.actions.contains(8192))
                    ||n.left<root.left||n.top<root.top||n.right>root.right||n.bottom>root.bottom
                    ||n.left>=n.right||n.top>=n.bottom)return false;
            return text==null?n.text.length()==1&&n.text.charAt(0)>='\uE000'&&n.text.charAt(0)<='\uF8FF':text.equals(n.text);
        }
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

    /** Observed native login is a blocking prerequisite. This mapper neither
     * copies account data nor authorizes login, navigation or business success. */
    private static boolean authenticationRequired(Tree tree){
        try{
            if(tree.has(PREFIX+"bt_submit_inquire")||tree.has(PREFIX+"calendar_month_title_left_tv")
                    ||tree.has("单程列表页"))return false;
            if(personalizedAuthenticationRequired(tree))return true;
            Node container=tree.id(PREFIX+"llLogin"),title=tree.id(PREFIX+"tvLoginTitle");
            if(!"android.widget.LinearLayout".equals(container.clazz)
                    ||!"android.widget.FrameLayout".equals(tree.parentClass(container))
                    ||!title.within(container)||!"android.widget.TextView".equals(title.clazz)
                    ||!"手机验证码登录".equals(title.text)||title.clickable||title.editable||title.password
                    ||title.scrollable||title.children!=0)return false;
            Node submit=null,phone=null;
            for(Node node:tree.nodes){
                if(node.children<0||node.children>512)return false;
                if("0".equals(node.path)){if(!node.parent.isEmpty())return false;}
                else{
                    Node parent=tree.byId.get(node.parent);
                    int slot=Integer.parseInt(node.path.substring(node.path.lastIndexOf('/')+1));
                    if(parent==null||slot>=parent.children)return false;
                }
                for(int i=0;i<node.children;i++)if(!tree.byPath.containsKey(node.path+"/"+i))return false;
                if((PREFIX+"tvDoLogin").equals(node.resource)){
                    if(submit!=null||!node.visible||!"android.widget.TextView".equals(node.clazz)
                            ||!"获取验证码".equals(node.text)||!node.clickable||node.editable||node.password
                            ||node.scrollable||node.children!=0||!node.path.startsWith(container.path+"/")
                            ||node.left<container.left||node.top<container.top||node.right>container.right
                            ||node.bottom>container.bottom||node.left>=node.right||node.top>=node.bottom)return false;
                    submit=node;
                }
                if(node.within(container)&&"android.widget.EditText".equals(node.clazz)&&node.editable){
                    if(phone!=null||node.password||node.scrollable||node.children!=0)return false;
                    phone=node;
                }
            }
            return submit!=null&&phone!=null;
        }catch(Exception incomplete){return false;}
    }

    /** The captured carrier one-click login screen is a prerequisite, never a
     * login grant. Account values are checked in place and are not copied out. */
    private static boolean personalizedAuthenticationRequired(Tree tree){
        if(tree.nodes.size()!=18)return false;
        String[] paths={"0","0/0","0/0/0","0/0/1","0/0/2","0/0/3","0/0/4","0/0/5","0/0/6","0/0/7","0/0/8","0/0/9","0/0/10","0/0/11","0/0/12","0/0/13","0/0/14","0/0/7/0"};
        String[] resources={"","ctrip.android.view:id/login_scroll_layout","ctrip.android.view:id/ivTitleBarLeftBtn","ctrip.android.view:id/tvTitleBarRightBtn","ctrip.android.view:id/ivPersonalizedHeadPortrait","ctrip.android.view:id/tvPersonalizedUsername","ctrip.android.view:id/tvPersonalizedSubtitle","ctrip.android.view:id/bLoginBtn","ctrip.android.view:id/tvLoginMiddle","ctrip.android.view:id/rlSelectIcon","ctrip.android.view:id/tvServiceProtocolRemark","ctrip.android.view:id/tvServiceProtocol","","ctrip.android.view:id/tvServicePolicy","","ctrip.android.view:id/tvCarrierServicePolicy","","ctrip.android.view:id/ivSelectIcon"};
        String[] classes={"android.widget.FrameLayout","android.widget.ScrollView","android.widget.ImageView","android.widget.TextView","android.widget.ImageView","android.widget.TextView","android.widget.TextView","android.widget.Button","android.widget.TextView","android.widget.RelativeLayout","android.widget.TextView","android.widget.TextView","android.widget.TextView","android.widget.TextView","android.widget.TextView","android.widget.TextView","android.widget.TextView","android.widget.ImageView"};
        String[] texts={"","","","","",null,"账号安全，放心登录","本机号码一键登录","其他登录方式","","阅读并同意携程的","《服务协议》","和","《个人信息保护指引》","以及","《中国电信认证服务条款》","，未注册手机号将自动注册",""};
        String[] descriptions={"","","返回","","",null,"","","","","阅读并同意携程的，服务协议和个人信息保护指引，以及《中国电信认证服务条款》，未注册手机号将自动注册","","","","","","","勾选服务协议和个人信息保护指引"};
        int[] children={1,15,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0};
        boolean[] visible={true,true,true,false,true,true,true,true,true,true,true,true,true,true,true,true,true,true};
        boolean[] enabled={true,true,true,true,false,true,true,true,true,true,true,true,true,true,true,true,true,true};
        boolean[] clickable={false,false,true,false,false,false,false,true,true,true,false,true,false,true,false,true,false,false};
        for(int i=0;i<paths.length;i++){
            Node node=tree.byPath.get(paths[i]);
            if(node==null||!resources[i].equals(node.resource)||!classes[i].equals(node.clazz)
                    ||node.children!=children[i]||node.visible!=visible[i]||node.enabled!=enabled[i]
                    ||node.clickable!=clickable[i]||node.editable||node.password||node.scrollable
                    ||node.selected||node.checkable||node.checked||node.actions.contains(16)!=clickable[i]
                    ||node.actions.contains(32)||node.actions.contains(2097152)
                    ||node.actions.contains(4096)||node.actions.contains(8192))return false;
            if(texts[i]==null){
                if(!node.text.matches("1[3-9][0-9]\\*{4}[0-9]{4}")
                        ||!("手机号"+node.text.substring(0,3)+"，尾号"+node.text.substring(7)).equals(node.description))return false;
            }else if(!texts[i].equals(node.text)||!descriptions[i].equals(node.description))return false;
            if("0".equals(node.path)){
                if(!node.parent.isEmpty()||!node.usable())return false;
            }else{
                Node parent=tree.byId.get(node.parent);
                if(parent==null||!parent.path.equals(parent(node.path))
                        ||node.left<parent.left||node.top<parent.top||node.right>parent.right||node.bottom>parent.bottom
                        ||node.left>node.right||node.top>=node.bottom)return false;
                if(node.visible&&node.left==node.right)return false;
                if(!node.visible&&node.left!=node.right)return false;
            }
            for(int slot=0;slot<node.children;slot++)
                if(!tree.byPath.containsKey(node.path+"/"+slot))return false;
        }
        return true;
    }

    static Page inspect(JSONArray actualNodes,int window){
        Page p=new Page();try{
            Tree t=new Tree(actualNodes,window);p.tree=t;
            if(authenticationRequired(t)){p.reason="AUTHENTICATION_REQUIRED";return p;}
            for(String overlay:Arrays.asList("列表页头部重新搜索","单程TripSwitcherCity","单程TripSwitcherDate",PREFIX+"sdk_dis_ad_close",
                    PREFIX+"common_boot_permission_content_tv"))if(t.hasVisible(overlay)){p.reason="OVERLAY_OR_PROMOTION";return p;}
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
