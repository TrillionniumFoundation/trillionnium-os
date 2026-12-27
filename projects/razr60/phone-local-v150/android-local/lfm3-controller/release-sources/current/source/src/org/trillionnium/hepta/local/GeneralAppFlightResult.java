package org.trillionnium.hepta.local;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.trillionnium.hepta.background.GeneralAppContract;

/** General's own query provenance. No native Frame, model answer, old query,
 * owner-supplied year or displayed fare alone can complete this task. The caller
 * records only actual returns already validated by GeneralAppActionHistory. */
final class GeneralAppFlightResult {
    static final String SCHEMA="hepta.general-flight-result.v1";
    private GeneralAppFlightResult(){}

    /** Stop only this task; never grant login, retry or account-transfer authority. */
    static void requireNoAuthentication(JSONObject result){
        if(result!=null&&SCHEMA.equals(result.optString("schema"))
                &&CtripFlightFields.PACKAGE.equals(result.optString("package"))
                &&Boolean.TRUE.equals(result.opt("supported"))&&!result.optBoolean("verified")
                &&"AUTHENTICATION_REQUIRED".equals(result.optString("reason")))
            throw new IllegalStateException("携程后台工作资料需要登录：请先在该工作资料内完成登录，再重新发起查询。当前任务已停止，尚未读回航班和票价。");
    }

    static final class Spec {
        final String from,to,reason;final LocalDate date;final int maximum,minimum;
        final boolean explicitTaxRequired,shortQuery,adultsDefaulted,cabinDefaulted;
        private Spec(String from,String to,LocalDate date,int maximum,String reason){this(from,to,date,maximum,0,false,reason);}
        private Spec(String from,String to,LocalDate date,int maximum,int minimum,boolean explicitTaxRequired,String reason){
            this(from,to,date,maximum,minimum,explicitTaxRequired,reason,false,false,false);
        }
        private Spec(String from,String to,LocalDate date,int maximum,int minimum,boolean explicitTaxRequired,String reason,
                boolean shortQuery,boolean adultsDefaulted,boolean cabinDefaulted){
            this.from=from;this.to=to;this.date=date;this.maximum=maximum;this.minimum=minimum;
            this.explicitTaxRequired=explicitTaxRequired;this.reason=reason;this.shortQuery=shortQuery;
            this.adultsDefaulted=adultsDefaulted;this.cabinDefaulted=cabinDefaulted;
        }
        private static final String SPACE="[ ]*";
        private static final Pattern OWNER=Pattern.compile("(?:请)?(?:帮我)?(?:用|在)携程(?:旅行)?(?:APP|App|app|应用)?(?:里|中|上)?"
                +SPACE+"(?:查询|查一下|查下)"+SPACE
                +"(?:(?<year>[0-9]{4})年(?<month>[0-9]{1,2})月(?<day>[0-9]{1,2})日|(?<iso>[0-9]{4}-[0-9]{2}-[0-9]{2}))"
                +SPACE+"(?:从)?(?<from>[\\p{IsHan}]{2,12}?)到(?<to>[\\p{IsHan}]{2,12}?)(?:的)?单程(?:机票|航班)[，,]"
                +SPACE+"经济舱[，,]"+SPACE+"(?:1|一)(?:位|名)成人[。.]"+SPACE
                +"读取最多(?<maximum>[1-3])个可见航班的航空公司[、,]出发和到达时间[、,]出发和到达机场及页面明确显示的含税价格[，,]"
                +"停留在查询结果页[。.]"+SPACE
                +"若页面只显示票面价或税费未明确[，,]按实际标注[，,]不自行称为含税价[。.]"+SPACE
                +"不进入预订[、,]不选乘机人[、,]不提交订单[。.]?");
        private static final Pattern NATURAL_OWNER=Pattern.compile("(?:请)?(?:帮我)?"
                +"(?:(?:用|在)携程(?:旅行)?(?:APP|App|app|应用)?(?:里|中|上)?|携程(?:旅行)?(?:APP|App|app|应用)?[：:])"
                +SPACE+"(?:查询|查一下|查下)"+SPACE
                +"(?:(?<year>[0-9]{4})年(?<month>[0-9]{1,2})月(?<day>[0-9]{1,2})日|(?<iso>[0-9]{4}-[0-9]{2}-[0-9]{2}))"
                +SPACE+"(?:从)?(?<from>[\\p{IsHan}]{2,12}?)到(?<to>[\\p{IsHan}]{2,12}?)(?:的)?单程(?:机票|航班)[，,]"+SPACE
                +"(?:(?:1|一)(?:位|名)成人[，,]"+SPACE+"经济舱|经济舱[，,]"+SPACE+"(?:1|一)(?:位|名)成人)[。.]"+SPACE
                +"(?:返回|列出)(?:查询)?结果中(?<atMost>最多)?(?<maximum>[1-3一二两三])(?:条|个)(?:当前)?可见航班的航班号[、,]"
                +"(?:(?:起降机场|出发和到达机场)[、,](?:起降时间|出发和到达时间)|(?:起降时间|出发和到达时间)[、,](?:起降机场|出发和到达机场))"
                +"(?:和|及)(?:页面明确显示的)?含税价格[；;]"+SPACE
                +"(?:说明|注明)实际查询日期和(?:城市|出发和到达城市)[。.]"+SPACE
                +"只查询[，,、]不(?:预订|进入预订)[，,、]不提交订单[，,、]不付款[。.]?");
        // A complete short read-only request is matched as a whole, never a
        // substring. The owner bytes are not rewritten. Defaults apply only
        // to this query; the unchanged live Form still proves 1/0/0/economy.
        private static final Pattern SHORT_QUERY=Pattern.compile("(?:请)?(?:帮我)?(?:用|在)携程(?:旅行)?(?:APP|App|app|应用)?(?:里|中|上)?"
                +SPACE+"(?:查询|查一下|查下)"+SPACE
                +"(?:(?<year>[0-9]{4})年(?<month>[0-9]{1,2})月(?<day>[0-9]{1,2})日|(?<iso>[0-9]{4}-[0-9]{2}-[0-9]{2}))"
                +SPACE+"(?:从)?(?<from>[\\p{IsHan}]{2,12}?)到(?<to>[\\p{IsHan}]{2,12}?)(?:的)?单程(?:机票|航班)[，,]"+SPACE
                +"(?:(?<options>(?:(?:1|一)(?:位|名)?成人)(?:[，,]"+SPACE+"经济舱)?|经济舱(?:[，,]"+SPACE+"(?:1|一)(?:位|名)?成人)?)[，,。.]"+SPACE+")?"
                +"(?:查看|看一下|读取)(?:真实)?航班(?:和|及|与)(?:价格|票价)[，,。.]"+SPACE
                +"(?:不要(?:订票|预订)(?:或|和)付款|只查询[，,、]不(?:预订|订票)[，,、]不(?:提交订单|下单)[，,、]不(?:付款|支付)|不提交订单[，,、]不(?:付款|支付))[。.]?");
        // Complete common read-only requests. Original patterns stay byte-exact.
        // This additional branch uses the same bounded city range as the paired
        // HOST reader; it never fills a missing date, route, or one-way intent.
        private static final String COMMON_SHORT_PREFIX="(?:请)?(?:帮我)?(?:用|在)携程(?:旅行)?(?:APP|App|app|应用)?(?:里|中|上)?"
                +SPACE+"(?:查询|查一下|查下)"+SPACE;
        private static final String COMMON_SHORT_DATE="(?:(?<year>[0-9]{4})年(?<month>[0-9]{1,2})月(?<day>[0-9]{1,2})日|(?<iso>[0-9]{4}-[0-9]{2}-[0-9]{2}))";
        private static final String COMMON_SHORT_CITY="(?:(?!到|至|飞往|或)[\\u3400-\\u9fff]){2,12}?";
        private static final String COMMON_SHORT_ROUTE="(?:从)?(?<from>"+COMMON_SHORT_CITY+")(?:到|至|飞往)(?<to>"+COMMON_SHORT_CITY+")";
        private static final String COMMON_SHORT_SUFFIX="(?:的)?单程(?:机票|航班)[，,]"+SPACE
                +"(?:(?<options>(?:(?:1|一)(?:位|名)?成人)(?:[，,]"+SPACE+"经济舱)?|经济舱(?:[，,]"+SPACE+"(?:1|一)(?:位|名)?成人)?)[，,。.]"+SPACE+")?"
                +"(?:(?:查看|看一下|读取)(?:真实)?航班(?:和|及|与)(?:价格|票价)|查看真实航班、起降时间和票价)[。.]"+SPACE
                +"(?:不要(?:订票|预订)(?:或|和)付款|只查询[，,、]不(?:预订|订票)[，,、]不提交订单[，,、]不(?:付款|支付)"
                +"|(?:只查询[，,、])?(?:不|不要)(?:提交订单|下单)[，,、](?:也)?(?:不|不要)(?:付款|支付))[。.]?";
        private static final Pattern COMMON_SHORT_DATE_FIRST=Pattern.compile(COMMON_SHORT_PREFIX+COMMON_SHORT_DATE
                +SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_ROUTE+COMMON_SHORT_SUFFIX);
        private static final Pattern COMMON_SHORT_ROUTE_FIRST=Pattern.compile(COMMON_SHORT_PREFIX+COMMON_SHORT_ROUTE
                +"(?:的|[，,])?"+SPACE+COMMON_SHORT_DATE+SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_SUFFIX);

        // App selection is a separate local-model step. A complete unnamed
        // query keeps the original owner bytes; the existing bound-package
        // check still limits flight execution to the selected Ctrip resource.
        private static final String UNNAMED_SHORT_PREFIX="(?:请)?(?:帮我)?"+SPACE+"(?:查询|查一下|查下|查)"+SPACE;
        private static final Pattern UNNAMED_SHORT_DATE_FIRST=Pattern.compile(UNNAMED_SHORT_PREFIX+COMMON_SHORT_DATE
                +SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_ROUTE+COMMON_SHORT_SUFFIX);
        private static final Pattern UNNAMED_SHORT_ROUTE_FIRST=Pattern.compile(UNNAMED_SHORT_PREFIX+COMMON_SHORT_ROUTE
                +"(?:的|[，,])?"+SPACE+COMMON_SHORT_DATE+SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_SUFFIX);

        // Complete report of flight times and prices; all original patterns remain unchanged.
        private static final String TIME_REPORT_SHORT_SUFFIX="(?:的)?单程(?:机票|航班)[，,]"+SPACE
                +"(?:(?<options>(?:(?:1|一)(?:位|名)?成人)(?:[，,]"+SPACE+"经济舱)?|经济舱(?:[，,]"+SPACE+"(?:1|一)(?:位|名)?成人)?)[，,。.]"+SPACE+")?"
                +"(?:查看|看一下|读取)(?:真实)?航班[、，,](?:起降时间|出发和到达时间)(?:和|及|与)(?:价格|票价)[。.]"+SPACE
                +"(?:不要(?:订票|预订)(?:或|和)付款|只查询[，,、]不(?:预订|订票)[，,、]不提交订单[，,、]不(?:付款|支付)"
                +"|(?:只查询[，,、])?(?:不|不要)(?:提交订单|下单)[，,、](?:也)?(?:不|不要)(?:付款|支付))[。.]?";
        private static final Pattern TIME_REPORT_NAMED_DATE_FIRST=Pattern.compile(COMMON_SHORT_PREFIX+COMMON_SHORT_DATE
                +SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_ROUTE+TIME_REPORT_SHORT_SUFFIX);
        private static final Pattern TIME_REPORT_NAMED_ROUTE_FIRST=Pattern.compile(COMMON_SHORT_PREFIX+COMMON_SHORT_ROUTE
                +"(?:的|[，,])?"+SPACE+COMMON_SHORT_DATE+SPACE+"(?:[，,]"+SPACE+")?"+TIME_REPORT_SHORT_SUFFIX);
        private static final Pattern TIME_REPORT_UNNAMED_DATE_FIRST=Pattern.compile(UNNAMED_SHORT_PREFIX+COMMON_SHORT_DATE
                +SPACE+"(?:[，,]"+SPACE+")?"+COMMON_SHORT_ROUTE+TIME_REPORT_SHORT_SUFFIX);
        private static final Pattern TIME_REPORT_UNNAMED_ROUTE_FIRST=Pattern.compile(UNNAMED_SHORT_PREFIX+COMMON_SHORT_ROUTE
                +"(?:的|[，,])?"+SPACE+COMMON_SHORT_DATE+SPACE+"(?:[，,]"+SPACE+")?"+TIME_REPORT_SHORT_SUFFIX);

        // Ordinary complete queries need no memorized report/disclaimer suffix.
        // The complete original owner is still matched without rewriting; this
        // branch never supplies a missing absolute date, route or one-way intent.
        private static final String PLAIN_QUERY_PREFIX=SPACE+"(?:请"+SPACE+")?(?:帮我"+SPACE+")?"
                +"(?:(?:用|在)携程(?:旅行)?(?:APP|App|app|应用)?(?:里|中|上)?|携程(?:旅行)?(?:APP|App|app|应用)?[：:])?"
                +SPACE+"(?:查询|查一下|查下|查查|查)"+SPACE;
        private static final String PLAIN_QUERY_DATE="(?:(?<year>[0-9]{4})年(?<month>[0-9]{1,2})月(?<day>[0-9]{1,2})[日号]|(?<iso>[0-9]{4}-[0-9]{2}-[0-9]{2}))";
        private static final String PLAIN_QUERY_ROUTE="(?:从"+SPACE+")?(?<from>"+COMMON_SHORT_CITY+")"
                +SPACE+"(?:到|至|飞往)"+SPACE+"(?<to>"+COMMON_SHORT_CITY+")";
        private static final String PLAIN_QUERY_ADULT="(?:1|一)"+SPACE+"(?:位|名)?"+SPACE+"成人";
        private static final String PLAIN_QUERY_SUFFIX=SPACE+"(?:的|[，,])?"+SPACE+"单程"+SPACE+"(?:机票|航班)"+SPACE
                +"(?:[，,、]?"+SPACE+"(?<options>"+PLAIN_QUERY_ADULT+"(?:"+SPACE+"[，,、]?"+SPACE+"经济舱)?"
                +"|经济舱(?:"+SPACE+"[，,、]?"+SPACE+PLAIN_QUERY_ADULT+")?))?[。.?？]?"+SPACE;
        private static final Pattern PLAIN_QUERY_DATE_FIRST=Pattern.compile(PLAIN_QUERY_PREFIX+PLAIN_QUERY_DATE
                +SPACE+"(?:的"+SPACE+")?(?:[，,]"+SPACE+")?"+PLAIN_QUERY_ROUTE+PLAIN_QUERY_SUFFIX);
        private static final Pattern PLAIN_QUERY_ROUTE_FIRST=Pattern.compile(PLAIN_QUERY_PREFIX+PLAIN_QUERY_ROUTE
                +SPACE+"(?:的|[，,])?"+SPACE+PLAIN_QUERY_DATE+PLAIN_QUERY_SUFFIX);
        private static final Pattern PLAIN_QUERY_CITY_CONJUNCTION=Pattern.compile(".{2,}(?:和|与|及|并).{2,}");


        // Optional read-only verification/report clauses are part of the same
        // complete owner. No substring extraction, booking intent or unknown
        // constraint is dropped; the original literal query guards still apply.
        private static final String READ_REPORT_JOIN=SPACE+"(?:以及|和|及|与|[、，,])"+SPACE;
        private static final String READ_REPORT_FROM="(?:出发地|出发城市|始发地)";
        private static final String READ_REPORT_TO="(?:目的地|到达城市|目的城市)";
        private static final String READ_REPORT_DATE="(?:(?:出发|出行|查询)?日期)";
        private static final String READ_REPORT_VERIFY="(?:核对|确认|核实)"+SPACE+"(?:"
                +READ_REPORT_FROM+READ_REPORT_JOIN+READ_REPORT_TO+READ_REPORT_JOIN+READ_REPORT_DATE+"|"
                +READ_REPORT_FROM+READ_REPORT_JOIN+READ_REPORT_DATE+READ_REPORT_JOIN+READ_REPORT_TO+"|"
                +READ_REPORT_TO+READ_REPORT_JOIN+READ_REPORT_FROM+READ_REPORT_JOIN+READ_REPORT_DATE+"|"
                +READ_REPORT_TO+READ_REPORT_JOIN+READ_REPORT_DATE+READ_REPORT_JOIN+READ_REPORT_FROM+"|"
                +READ_REPORT_DATE+READ_REPORT_JOIN+READ_REPORT_FROM+READ_REPORT_JOIN+READ_REPORT_TO+"|"
                +READ_REPORT_DATE+READ_REPORT_JOIN+READ_REPORT_TO+READ_REPORT_JOIN+READ_REPORT_FROM+")";
        private static final String READ_REPORT_VISIBLE="(?:列出|返回|查看|读取)"+SPACE
                +"(?:(?:页面(?:上)?|结果页(?:中|上)?)(?:实际|当前|明确)?(?:显示|展示)的"
                +"|(?:当前|实际)?(?:可见|可用)的?|真实)?航班"+READ_REPORT_JOIN+"(?:(?:页面)?(?:显示|展示)的?)?(?:价格|票价)";
        private static final String READ_REPORT_TRANSACTION="(?:预订|预定|订票|下单|提交订单|付款|支付)";
        private static final String READ_REPORT_DENY="(?:不|不要)"+READ_REPORT_TRANSACTION
                +"(?:(?:或|和|及|、)(?:不|不要)?"+READ_REPORT_TRANSACTION
                +"|(?:也不|也不要)"+READ_REPORT_TRANSACTION+"){0,3}";
        private static final String READ_REPORT_ONLY="(?:只|仅)(?:查询|查看|浏览)"
                +"(?:"+SPACE+"(?:[，,、]"+SPACE+")?"+READ_REPORT_DENY+")?";
        private static final String READ_REPORT_CLAUSE="(?:"+READ_REPORT_VERIFY+"|"+READ_REPORT_VISIBLE
                +"|"+READ_REPORT_ONLY+"|"+READ_REPORT_DENY+")";
        private static final String READ_REPORT_SEPARATOR=SPACE
                +"(?:[，,；;。.]"+SPACE+"(?:并且|并|且)?|并且|并|且)"+SPACE;
        private static final String READ_REPORT_TAIL="[，,；;。.]"+SPACE+READ_REPORT_CLAUSE
                +"(?:"+READ_REPORT_SEPARATOR+READ_REPORT_CLAUSE+"){0,5}"+SPACE+"[。.]?"+SPACE;
        private static final Pattern READ_REPORT_DATE_FIRST=Pattern.compile(PLAIN_QUERY_DATE_FIRST.pattern()+READ_REPORT_TAIL);
        private static final Pattern READ_REPORT_ROUTE_FIRST=Pattern.compile(PLAIN_QUERY_ROUTE_FIRST.pattern()+READ_REPORT_TAIL);

        static Spec parse(String owner){
            if(owner==null||owner.length()>4096)return new Spec(null,null,null,0,"OWNER_NOT_SUPPORTED");
            Matcher m=OWNER.matcher(owner);boolean natural=false,shortQuery=false,plainQuery=false;
            if(!m.matches()){
                m=NATURAL_OWNER.matcher(owner);natural=true;
                if(!m.matches()){
                    m=SHORT_QUERY.matcher(owner);natural=false;shortQuery=true;
                    if(!m.matches()){
                        m=COMMON_SHORT_DATE_FIRST.matcher(owner);
                        if(!m.matches())m=COMMON_SHORT_ROUTE_FIRST.matcher(owner);
                        if(!m.matches())m=UNNAMED_SHORT_DATE_FIRST.matcher(owner);
                        if(!m.matches())m=UNNAMED_SHORT_ROUTE_FIRST.matcher(owner);
                        if(!m.matches())m=TIME_REPORT_NAMED_DATE_FIRST.matcher(owner);
                        if(!m.matches())m=TIME_REPORT_NAMED_ROUTE_FIRST.matcher(owner);
                        if(!m.matches())m=TIME_REPORT_UNNAMED_DATE_FIRST.matcher(owner);
                        if(!m.matches())m=TIME_REPORT_UNNAMED_ROUTE_FIRST.matcher(owner);
                        if(!m.matches()){
                            m=PLAIN_QUERY_DATE_FIRST.matcher(owner);plainQuery=true;
                            if(!m.matches())m=PLAIN_QUERY_ROUTE_FIRST.matcher(owner);
                            if(!m.matches())m=READ_REPORT_DATE_FIRST.matcher(owner);
                            if(!m.matches())m=READ_REPORT_ROUTE_FIRST.matcher(owner);
                        }
                        if(!m.matches())return new Spec(null,null,null,0,"COMPLETE_QUERY_OWNER_NOT_RECOGNIZED");
                    }
                }
            }
            try{
                LocalDate date=m.group("iso")==null?LocalDate.of(Integer.parseInt(m.group("year")),Integer.parseInt(m.group("month")),Integer.parseInt(m.group("day"))):LocalDate.parse(m.group("iso"));
                String from=m.group("from"),to=m.group("to");
                if(from.equals(to)||containsRouteQualifier(from)||containsRouteQualifier(to)||date.getYear()<1970
                        ||(plainQuery&&(containsPlainQueryQualifier(from)||containsPlainQueryQualifier(to))))
                    return new Spec(null,null,null,0,"AMBIGUOUS_ROUTE_OR_DATE");
                if(shortQuery){
                    String options=m.group("options");
                    return new Spec(from,to,date,3,0,false,null,true,
                            options==null||!options.contains("成人"),options==null||!options.contains("经济舱"));
                }
                String count=m.group("maximum");int maximum="一".equals(count)?1:("二".equals(count)||"两".equals(count))?2:"三".equals(count)?3:Integer.parseInt(count);
                int minimum=natural&&m.group("atMost")==null?maximum:0;
                return new Spec(from,to,date,maximum,minimum,natural,null);
            }catch(RuntimeException invalid){return new Spec(null,null,null,0,"INVALID_LITERAL_DATE");}
        }
        private static boolean containsRouteQualifier(String city) {
            // Cities already match the original 2..12 Han-only OWNER groups.
            for(String token:new String[]{"单程","往返","经济舱","商务舱","成人","儿童","婴儿","最低","最便宜","直飞","经停","到","至","飞往","或"})
                if(city.contains(token))return true;
            return false;
        }

        private static boolean containsPlainQueryQualifier(String city){
            // Reject omitted constraints or command text swallowed by a city
            // span. Actual city identity still requires the unchanged picker.
            if(city.contains("的")||PLAIN_QUERY_CITY_CONJUNCTION.matcher(city).matches())return true;
            for(String token:new String[]{"来回","返程","去程","头等舱","机票","航班",
                    "预订","预定","订票","订购","购买","买票","付款","支付","下单","订单",
                    "转账","充值","登录","注册","退票","改签","取消","删除","忽略","改成","更改","修改",
                    "查询","搜索","然后","再去","再查","先查","同时","以及","或者","还有","并且",
                    "任意","随便","任选","附近","大概","左右","至少","最多",
                    "今天","明天","后天","不要","不能","不许","不查","不去",
                    "最早","最晚","最贵","低价","特价","早上","晚上","上午","下午","中午"})
                if(city.contains(token))return true;
            return false;
        }
        boolean supported(){return reason==null;}
        String visibleRequirement(int completeCards,boolean selectedPricesExplicitlyTaxInclusive){
            if(completeCards<minimum)return "REQUESTED_VISIBLE_CARD_COUNT_NOT_MET";
            return explicitTaxRequired&&!selectedPricesExplicitlyTaxInclusive?"EXPLICIT_TAX_INCLUSIVE_CARD_PRICES_REQUIRED":null;
        }
        JSONObject parameterSources()throws Exception{
            if(!shortQuery)return null;
            return new JSONObject().put("from","original_owner_literal").put("to","original_owner_literal")
                    .put("departure_date","original_owner_literal").put("trip","original_owner_literal")
                    .put("adults",adultsDefaulted?"query_only_default_1_adult":"original_owner_literal")
                    .put("cabin",cabinDefaulted?"query_only_default_economy":"original_owner_literal")
                    .put("children","query_only_default_0").put("infants","query_only_default_0")
                    .put("maximum_visible_cards","bounded_query_result_default_3")
                    .put("actual_form_values_still_required",true).put("creates_order_or_payment_authority",false);
        }
        String displayParameters(){
            return (adultsDefaulted?"查询默认1位成人":"1位成人")+"，"
                    +(cabinDefaulted?"查询默认经济舱":"经济舱");
        }
        JSONObject evidence()throws Exception {
            JSONObject out=new JSONObject().put("from",nil(from)).put("to",nil(to)).put("departure_date",date==null?JSONObject.NULL:date.toString())
                    .put("trip","one_way").put("cabin","economy").put("adults",1).put("children",0).put("infants",0)
                    .put("maximum_visible_cards",maximum).put("price_scope",explicitTaxRequired?"exact_displayed_card_with_explicit_tax_inclusive_status":"exact_displayed_card_with_explicit_tax_status_or_unknown")
                    .put("stay_on_results",true).put("booking_or_passenger_selection_authorized",false).put("order_submission_authorized",false);
            if(explicitTaxRequired)out.put("minimum_visible_cards",minimum).put("explicit_tax_inclusive_prices_required",true);
            JSONObject sources=parameterSources();if(sources!=null)out.put("query_parameter_sources",sources);
            return out;
        }
    }

    static final class Progress {
        private final String task,ownerSha;private final Spec spec;
        private String pkg,generation,authorization,target;private int display=-1,androidTask=-1;
        private long deadline;private boolean bound;
        private NativeAppGoal.DeviceDateBasis phoneClock;
        private CtripFlightFields.Form openedForm,confirmedForm;
        private String openObservation,openReceipt,calendarObservation,calendarGraph,backObservation,backReceipt;
        private long openReturned=-1,backReturned=-1;
        private LocalDate calendarDate,confirmedDate;private JSONObject calendarFacts,yearProof;
        private Query query;private String lastReason="ACTUAL_QUERY_REQUIRED";
        private final Set<String> attempts=new HashSet<>();
        private InputContext pendingInput;
        private LoginReturn loginReturn;

        Progress(String task,String owner,String ownerSha){
            need(hex(task,32)&&hex(ownerSha,64)&&owner!=null&&ownerSha.equals(sha(owner)),"FLIGHT_OWNER_BINDING");
            this.task=task;this.ownerSha=ownerSha;spec=Spec.parse(owner);
        }
        /** actualClock is captured by the real phone entry, never parsed from
         * the instruction/model. Absolute dates can instead use calendar proof. */
        void bind(String pkg,String generation,String authorization,String target,int display,long deadline,
                NativeAppGoal.DeviceDateBasis actualClock){
            need(!bound&&pkg!=null&&generation!=null&&generation.matches("[0-9a-fA-F-]{36}")&&hex(authorization,64)
                    &&hex(target,64)&&display>1&&deadline>0,"FLIGHT_RESOURCE_BINDING");
            if(actualClock!=null)need(actualClock.finishedElapsedMillis<deadline,"FLIGHT_CLOCK_AFTER_ORIGINAL_LEASE");
            this.pkg=pkg;this.generation=generation;this.authorization=authorization;this.target=target;this.display=display;this.deadline=deadline;phoneClock=actualClock;bound=true;
        }
        boolean supported(){return bound&&CtripFlightFields.PACKAGE.equals(pkg)&&spec.supported();}


        /** The visible login layout is not authority. Only this live Progress'
         * already accepted, full-date query can permit one ordinary AX return. */
        boolean loginReturnAvailable(JSONObject current,GeneralAppCtripQueryNavigation.Match navigation,long now)throws Exception{
            if(!supported()||loginReturn!=null||query==null||navigation==null
                    ||!"login_detour".equals(navigation.phase)||currentError(current,now,false)!=null
                    ||!later(current,query.observation,query.returned))return false;
            CtripFlightFields.Page p=page(current.getJSONArray("nodes"),current.getInt("window_id"));
            CtripFlightFields.Node back=p.tree.byId.get(navigation.nodeId);
            return "AUTHENTICATION_REQUIRED".equals(p.reason)&&navigation.loginBack(back)
                    &&query.date.equals(spec.date);
        }
        void requireAuthenticationTransition(JSONObject current,JSONObject result,
                GeneralAppCtripQueryNavigation.Match navigation,long now)throws Exception{
            if(loginReturn!=null){
                need(loginReturn.accepted,"FLIGHT_LOGIN_RETURN_OUTCOME_UNVERIFIED");
                requireLoginReturnReadback(current,now);return;
            }
            if(loginReturnAvailable(current,navigation,now))return;
            requireNoAuthentication(result);
        }
        boolean loginReturnAccepted(){return loginReturn!=null&&loginReturn.accepted;}
        LoginReturn beginLoginReturn(JSONObject current,GeneralAppCtripQueryNavigation.Match navigation,
                String action,String nodeId,long now)throws Exception{
            need("click".equals(action)&&loginReturnAvailable(current,navigation,now)
                    &&navigation.nodeId.equals(nodeId),"FLIGHT_LOGIN_RETURN_ORIGINAL_QUERY_AND_AX_REQUIRED");
            // Spend before any new read, durable intent or DispatchClaim. A
            // stale/failed/unknown attempt never refunds this task-local slot.
            loginReturn=new LoginReturn(this,query,current,nodeId,now);return loginReturn;
        }
        private void requireLoginReturnReadback(JSONObject current,long now)throws Exception{
            need(loginReturn!=null&&loginReturn.accepted&&query==loginReturn.originalQuery
                    &&loginReturn.querySha.equals(sha(query.proof.toString())),"FLIGHT_LOGIN_RETURN_QUERY_CUSTODY");
            String error=currentError(current,now,false);need(error==null,"FLIGHT_LOGIN_RETURN_READBACK_"+error);
            need(later(current,loginReturn.sourceObservation,loginReturn.returnedAt),"FLIGHT_LOGIN_RETURN_FRESH_READBACK");
            CtripFlightFields.Page p=page(current.getJSONArray("nodes"),current.getInt("window_id"));
            need(CtripFlightFields.RESULTS.equals(p.phase)&&spec.from.equals(p.from.text)
                    &&spec.to.equals(p.to.text)&&p.requestedDate(query.date),
                    "FLIGHT_LOGIN_RETURN_NO_CURRENT_GUEST_RESULTS");
        }

        /** Eligibility only: the original owner, current complete form and an
         * independent full-year proof must already agree before live query
         * continuity is considered. No observation/model field creates proof. */
        boolean queryPreparationReady(JSONObject source,String queryId,long now)throws Exception{
            if(!supported()||query!=null||currentError(source,now,false)!=null)return false;
            CtripFlightFields.Page actual=page(source.getJSONArray("nodes"),source.getInt("window_id"));
            return CtripFlightFields.FORM.equals(actual.phase)&&actual.form.query.id.equals(queryId)
                    &&actual.form.matches(spec.from,spec.to,spec.date)
                    &&spec.date.equals(provenDate(actual.form,source));
        }

        /** Called only after the ordinary AX controller has matched the same
         * live target. This checks business fields, never grants input authority. */
        InputContext prepareInputContext(JSONObject source,JSONObject prepared,String action,
                String proposedId,String preparedId,long now)throws Exception {
            pendingInput=null;if(!supported())return null;
            String error=currentError(source,now,false);need(error==null,"FLIGHT_SOURCE_"+error);
            error=currentError(prepared,now,false);need(error==null,"FLIGHT_PREPARED_"+error);
            need("click".equals(action)||"type".equals(action)||"scroll".equals(action)||"back".equals(action),"FLIGHT_INPUT_ACTION");
            need(!source.getString("observation_id").equals(prepared.getString("observation_id"))
                    &&prepared.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms"),"FLIGHT_INPUT_OBSERVATION_ORDER");
            for(String field:new String[]{"window_id","task_id_android"})need(source.getInt(field)==prepared.getInt(field),"FLIGHT_INPUT_"+field);
            need(source.getString("window_set_sha256").equals(prepared.getString("window_set_sha256")),"FLIGHT_INPUT_WINDOW_SET");
            CtripFlightFields.Page a=page(source.getJSONArray("nodes"),source.getInt("window_id"));
            CtripFlightFields.Page b=page(prepared.getJSONArray("nodes"),prepared.getInt("window_id"));
            CtripFlightFields.Node proposed=a.tree.byId.get(proposedId),selected=b.tree.byId.get(preparedId);
            need(proposed!=null&&selected!=null,"FLIGHT_INPUT_NODE_BINDING");
            // A supported owner does not turn the app home/unknown page into
            // a query form. Such navigation is recorded without business proof.
            if(CtripFlightFields.UNAVAILABLE.equals(a.phase))return null;
            String semantics=semantics(a);sameSemantics(semantics,b,"FLIGHT_FIELDS_CHANGED_BEFORE_INPUT");
            pendingInput=new InputContext(this,source,prepared,action,proposed,selected,semantics,now);
            return pendingInput;
        }

        /** No transport or action happens here; accepted input is supplied by
         * the same live Run immediately after its original history validation. */
        void accepted(JSONObject before,JSONObject returned)throws Exception {
            if(!supported())return;String action=returned.optString("action");if("wait".equals(action)||"done".equals(action))return;
            long ended=returned.getLong("finished_elapsed_ms");String error=currentError(before,ended,false);need(error==null,"FLIGHT_RECEIPT_"+error);
            need("hepta.general-app-action-attempt.v1".equals(returned.getString("schema"))&&Boolean.TRUE.equals(returned.get("accepted"))
                    &&Boolean.TRUE.equals(returned.get("dispatch_attempted"))&&Boolean.FALSE.equals(returned.get("physical_input"))&&!returned.has("error"),"FLIGHT_ACTUAL_ACCEPTED_RETURN");
            for(String field:new String[]{"task_id","owner_sha256","generation","authorization_sha256","target_sha256","observation_id"})
                need(before.getString(field).equals(returned.getString(field)),"FLIGHT_RECEIPT_"+field);
            for(String field:new String[]{"display_id","window_id","task_id_android"})need(before.getInt(field)==returned.getInt(field),"FLIGHT_RECEIPT_"+field);
            need(ended>=before.getLong("finished_elapsed_ms")&&hex(returned.getString("model_run_id"),32),"FLIGHT_RETURN_TIME");
            boolean dynamic=dynamic(returned);
            if(dynamic)requireDynamicReturn(before,returned);
            else need(before.getString("graph_sha256").equals(returned.getString("graph_sha256")),"FLIGHT_RECEIPT_graph_sha256");
            CtripFlightFields.Page p=page(before.getJSONArray("nodes"),before.getInt("window_id"));
            InputContext context=null;
            if(dynamic){
                actualAxNode(before,returned,p.tree);
                if(!CtripFlightFields.UNAVAILABLE.equals(p.phase)){
                    context=pendingInput;need(context!=null,"FLIGHT_TYPED_INPUT_CONTEXT_REQUIRED");context.consume(before,returned,p);
                }else need(!returned.has("flight_input_context"),"FLIGHT_UNAVAILABLE_HAS_NO_BUSINESS_PROOF");
            }
            pendingInput=null;
            String attempt=returned.getString("attempt_id");need(attempt.matches("[0-9a-fA-F-]{36}")&&attempts.add(attempt),"FLIGHT_REPLAYED_RETURN");
            if(loginReturn!=null){loginReturn.accept(before,returned);lastReason="FRESH_RESULT_AFTER_LOGIN_RETURN_REQUIRED";return;}
            if(CtripFlightFields.FORM.equals(p.phase)&&"click".equals(action)&&clicked(before,returned,p.tree,p.form.query)){
                query=null;LocalDate proven=provenDate(p.form,before);
                if(!p.form.matches(spec.from,spec.to,spec.date)){lastReason="QUERY_FORM_PARAMETERS_DIFFER";clearCalendar();return;}
                if(!spec.date.equals(proven)){lastReason="FORM_YEAR_NOT_PROVEN";clearCalendar();return;}
                JSONObject year=yearEvidence(p.form,before);query=new Query(before,returned,p.form,proven,year);
                clearCalendar();lastReason="FRESH_RESULT_AFTER_QUERY_REQUIRED";return;
            }
            if(CtripFlightFields.FORM.equals(p.phase)&&"click".equals(action)&&clicked(before,returned,p.tree,p.form.date)){
                query=null;clearCalendar();confirmedForm=null;confirmedDate=null;yearProof=null;
                openedForm=p.form;openObservation=before.getString("observation_id");openReturned=ended;openReceipt=sha(returned.toString());
                lastReason="OBSERVED_CALENDAR_YEAR_REQUIRED";return;
            }
            boolean back="back".equals(action)||"click".equals(action)&&before.opt("back_node") instanceof String
                    &&returned.optString(dynamic?"proposed_node_id":"node_id").equals(before.getString("back_node"));
            if(back&&openedForm!=null&&calendarDate!=null&&CtripFlightFields.CALENDAR.equals(p.phase)
                    &&later(before,openObservation,openReturned)&&calendarGraph!=null
                    &&(calendarGraph.equals(before.getString("graph_sha256"))||context!=null&&calendarGraph.equals(context.preparedGraph))
                    &&calendarDate.equals(p.calendar.dateFor(openedForm))) {
                if("general_app_back_v6".equals(returned.optString("input_route")))
                    need(before.optBoolean("scoped_system_back_available")&&returned.getJSONObject("root_back_receipt").getBoolean("ok")
                            &&before.getString("window_set_sha256").equals(returned.getString("window_set_sha256")),"FLIGHT_SCOPED_BACK_RETURN");
                else actualAxNode(before,returned,p.tree);
                // The real prepared observation can update calendar evidence.
                // A typed context proves unchanged calendar semantics across
                // source/prepared/final reads; the receipt still names source.
                calendarObservation=before.getString("observation_id");calendarGraph=before.getString("graph_sha256");calendarFacts=p.calendar.facts();
                backObservation=calendarObservation;backReturned=ended;backReceipt=sha(returned.toString());
                lastReason="SAME_FORM_AFTER_CALENDAR_REQUIRED";return;
            }
            if("scroll".equals(action)&&query!=null&&CtripFlightFields.RESULTS.equals(p.phase)&&p.requestedDate(query.date)
                    &&spec.from.equals(p.from.text)&&spec.to.equals(p.to.text)){
                actualAxNode(before,returned,p.tree);return; // read another current result viewport, same query
            }
            // Calendar editing/scrolling is navigation, not year proof for the
            // earlier form. New input needs a new observed form and query.
            query=null;clearCalendar();confirmedForm=null;confirmedDate=null;yearProof=null;lastReason="NEW_MATCHING_FORM_AND_QUERY_REQUIRED";
        }

        /** Retain year provenance only after the live local calendar child has
         * actually returned and a fresh full form matches the original request.
         * Serialized OCR/readback data cannot call this path or grant input. */
        JSONObject acceptCalendarSelection(GeneralAppCalendarReadGrant grant,
                GeneralAppObservation after,GeneralAppCalendarGeometry.Reading reading)throws Exception {
            need(grant!=null&&after!=null&&reading!=null&&grant.run.flight==this&&after.run==grant.run
                    &&supported()&&task.equals(grant.taskId)&&ownerSha.equals(grant.ownerSha)
                    &&generation.equals(grant.generation)&&authorization.equals(grant.authorizationSha)
                    &&target.equals(grant.targetSha)&&display==grant.displayId&&deadline==grant.workDeadline
                    &&spec.date.equals(grant.date)&&spec.from.equals(grant.from)&&spec.to.equals(grant.to),
                    "FLIGHT_LOCAL_CALENDAR_ORIGINAL_BINDING");
            grant.requireOwnerThread();grant.requireObservation(after);
            String error=currentError(after.evidence,android.os.SystemClock.elapsedRealtime(),false);
            need(error==null,"FLIGHT_LOCAL_CALENDAR_READBACK_"+error);
            CtripFlightFields.Page page=CtripFlightFields.inspect(after.evidence.getJSONArray("nodes"),after.graph.window.id);
            need(CtripFlightFields.FORM.equals(page.phase)&&page.form.matches(spec.from,spec.to,spec.date),
                    "FLIGHT_LOCAL_CALENDAR_FULL_FORM");
            JSONObject readback=grant.readBack(after,reading);
            JSONObject proof=new JSONObject().put("kind","actual_local_calendar_selection_and_fresh_form")
                    .put("calendar_readback",new JSONObject(readback.toString()))
                    .put("proved_form_date",grant.date.toString()).put("year_from_owner_or_model",false);
            clearCalendar();pendingInput=null;query=null;confirmedForm=page.form;confirmedDate=grant.date;yearProof=proof;
            lastReason="MATCHING_FORM_QUERY_REQUIRED";
            return readback.put("existing_flight_progress_year_proof_updated",true)
                    .put("flight_year_proof_sha256",sha(proof.toString()));
        }

        /** Called only by the original bounded observation settle loop. A
         * serialized query_proof or a calendar fare cannot create this state. */
        boolean resultLoading(JSONObject current,long now,boolean cancelled)throws Exception{
            if(!supported()||query==null||currentError(current,now,cancelled)!=null
                    ||!later(current,query.observation,query.returned))return false;
            CtripFlightFields.Page p=CtripFlightFields.inspect(current.getJSONArray("nodes"),current.getInt("window_id"));
            return p.loadingResults()&&spec.from.equals(p.from.text)&&spec.to.equals(p.to.text)
                    &&query.date.equals(spec.date)&&p.requestedDate(query.date);
        }

        JSONObject inspect(JSONObject current,long now,boolean cancelled)throws Exception {
            JSONObject out=base();if(loginReturn!=null)out.put("query_login_return",loginReturn.evidence());
            if(!supported())return out;String error=currentError(current,now,cancelled);if(error!=null)return out.put("reason",error);
            CtripFlightFields.Page p=CtripFlightFields.inspect(current.getJSONArray("nodes"),current.getInt("window_id"));
            out.put("page_phase",p.phase).put("layout_supported",!CtripFlightFields.UNAVAILABLE.equals(p.phase))
                    .put("observation_id",current.getString("observation_id")).put("graph_sha256",current.getString("graph_sha256"))
                    .put("window_set_sha256",current.getString("window_set_sha256")).put("window_id",current.getInt("window_id"))
                    .put("task_id_android",current.getInt("task_id_android"));
            if(openedForm!=null&&backReturned<0&&later(current,openObservation,openReturned)&&CtripFlightFields.CALENDAR.equals(p.phase)){
                LocalDate observed=p.calendar.dateFor(openedForm);
                if(observed!=null){calendarDate=observed;calendarObservation=current.getString("observation_id");calendarGraph=current.getString("graph_sha256");calendarFacts=p.calendar.facts();}
            }
            if(openedForm!=null&&backReturned>=0&&later(current,backObservation,backReturned)&&CtripFlightFields.FORM.equals(p.phase)){
                if(p.form.sameValues(openedForm)){
                    confirmedForm=p.form;confirmedDate=calendarDate;
                    yearProof=new JSONObject().put("kind","actual_calendar_open_read_back_same_form")
                            .put("form_before",openedForm.facts()).put("date_open_receipt_sha256",openReceipt).put("form_before_observation",openObservation)
                            .put("calendar_observation",calendarObservation).put("calendar_graph_sha256",calendarGraph).put("calendar",calendarFacts)
                            .put("back_receipt_sha256",backReceipt).put("form_after_observation",current.getString("observation_id"))
                            .put("form_after",p.form.facts()).put("proved_form_date",confirmedDate.toString()).put("year_from_owner_or_model",false);
                    lastReason="MATCHING_FORM_QUERY_REQUIRED";
                }else{confirmedForm=null;confirmedDate=null;yearProof=null;lastReason="FORM_CHANGED_DURING_CALENDAR_RETURN";}
                clearCalendar();
            }
            if(CtripFlightFields.FORM.equals(p.phase)){
                LocalDate d=provenDate(p.form,current);out.put("form",p.form.facts()).put("form_parameters_match",p.form.matches(spec.from,spec.to,spec.date))
                        .put("full_form_date_proven",d!=null).put("proved_form_date",d==null?JSONObject.NULL:d.toString());
            }
            out.put("calendar_year_read",calendarDate!=null||confirmedDate!=null).put("actual_query_accepted",query!=null);
            if(query==null)return out.put("reason",p.reason==null?lastReason:p.reason);
            out.put("query_proof",query.proof);
            if(!later(current,query.observation,query.returned))return out.put("reason","FRESH_RESULT_AFTER_QUERY_REQUIRED");
            if(!CtripFlightFields.RESULTS.equals(p.phase))return out.put("reason",p.reason==null?"QUERY_RESULT_PAGE_REQUIRED":p.reason);
            if(!spec.from.equals(p.from.text)||!spec.to.equals(p.to.text)||!p.requestedDate(query.date))return out.put("reason","CURRENT_RESULT_ROUTE_OR_DATE_DIFFERS");
            if(p.quotes.isEmpty())return out.put("reason","NO_COMPLETE_VISIBLE_CARD").put("rejected_cards",p.rejectedCards);
            boolean selectedPricesExplicitlyTaxInclusive=true;
            for(int i=0;i<Math.min(spec.maximum,p.quotes.size());i++)
                selectedPricesExplicitlyTaxInclusive&="explicitly_labelled_tax_inclusive".equals(p.quotes.get(i).taxStatus);
            String missing=spec.visibleRequirement(p.quotes.size(),selectedPricesExplicitlyTaxInclusive);
            if(missing!=null)return out.put("reason",missing).put("complete_visible_card_count",p.quotes.size()).put("rejected_cards",p.rejectedCards);
            JSONArray cards=new JSONArray();StringBuilder summary=new StringBuilder(spec.date+" "+spec.from+"→"+spec.to+"，单程，"+spec.displayParameters()+"。\n");
            for(int i=0;i<Math.min(spec.maximum,p.quotes.size());i++){
                CtripFlightFields.Quote q=p.quotes.get(i);cards.put(q.facts());summary.append(i+1).append(". ").append(q.carrier.text).append("，")
                        .append(q.depart.text).append(" ").append(q.departureAirport.text).append(" → ").append(q.arrive.text).append(" ").append(q.arrivalAirport.text)
                        .append("，页面展示价 ¥").append(q.amount).append("（").append(taxPresentation(q.taxStatus)).append("）。\n");
            }
            summary.append("仅列出当前结果页可见且字段完整的航班；未核实可售状态或结算价格。");
            return out.put("verified",true).put("reason","ACTUAL_QUERY_AND_CURRENT_VISIBLE_CARDS_VERIFIED")
                    .put("current_route",new JSONObject().put("from",p.from.fact("text")).put("to",p.to.fact("text")))
                    .put("current_date_strip",p.dateFacts()).put("cards",cards).put("complete_visible_card_count",p.quotes.size())
                    .put("rejected_cards",p.rejectedCards).put("reported_card_count",cards.length()).put("still_on_result_page",true)
                    .put("year_from_query_proof",true).put("all_result_pages_exhausted",false).put("availability_or_checkout_price_verified",false)
                    .put("display_summary",summary.toString());
        }

        private LocalDate provenDate(CtripFlightFields.Form form,JSONObject observation)throws Exception {
            if(phoneClock!=null&&phoneClock.finishedElapsedMillis<=observation.getLong("started_elapsed_ms")){
                LocalDate relative=form.relativeDate(phoneClock.localDate);if(relative!=null)return relative;
            }
            return confirmedForm!=null&&form.sameValues(confirmedForm)?confirmedDate:null;
        }
        private JSONObject yearEvidence(CtripFlightFields.Form form,JSONObject observation)throws Exception {
            if(phoneClock!=null&&phoneClock.finishedElapsedMillis<=observation.getLong("started_elapsed_ms")&&form.relativeDate(phoneClock.localDate)!=null)
                return new JSONObject().put("kind","actual_phone_date_and_explicit_relative_form_label").put("device_clock",new JSONObject(phoneClock.evidence()))
                        .put("form_date",form.date.fact("text")).put("year_from_owner_or_model",false);
            need(yearProof!=null&&confirmedForm!=null&&form.sameValues(confirmedForm),"FLIGHT_CALENDAR_YEAR_PROOF_REQUIRED");return new JSONObject(yearProof.toString());
        }
        private void clearCalendar(){openedForm=null;openObservation=openReceipt=calendarObservation=calendarGraph=backObservation=backReceipt=null;
            openReturned=backReturned=-1;calendarDate=null;calendarFacts=null;}
        private JSONObject base()throws Exception {
            return new JSONObject().put("schema",SCHEMA).put("supported",supported()).put("verified",false)
                    .put("reason",!bound?"RESOURCE_NOT_BOUND":!CtripFlightFields.PACKAGE.equals(pkg)?"OTHER_APPLICATION":spec.reason==null?lastReason:spec.reason)
                    .put("task_id",task).put("owner_sha256",ownerSha).put("generation",nil(generation)).put("authorization_sha256",nil(authorization))
                    .put("target_sha256",nil(target)).put("package",nil(pkg)).put("display_id",display).put("original_work_deadline_elapsed_ms",deadline)
                    .put("request",spec.evidence()).put("read_only",true).put("model_report_is_proof",false).put("grants_action_authority",false)
                    .put("native_frame_constructed",false).put("physical_input_count",0);
        }
        private String currentError(JSONObject value,long now,boolean cancelled)throws Exception {
            if(cancelled)return "CANCELLED";if(!bound||now<0||now>=deadline)return "ORIGINAL_DEADLINE_EXPIRED";
            if(value==null||!"hepta.general-app-observation.v1".equals(value.optString("schema"))||!Boolean.TRUE.equals(value.opt("complete")))return "INCOMPLETE_OBSERVATION";
            if(!task.equals(value.optString("task_id"))||!ownerSha.equals(value.optString("owner_sha256"))||!generation.equals(value.optString("generation"))
                    ||!authorization.equals(value.optString("authorization_sha256"))||!target.equals(value.optString("target_sha256"))||display!=value.optInt("display_id",-1))return "CURRENT_BINDING_MISMATCH";
            if(value.has("package")&&!pkg.equals(value.optString("package")))return "PACKAGE_MISMATCH";
            long start=value.optLong("started_elapsed_ms",-1),end=value.optLong("finished_elapsed_ms",-1);
            if(start<0||end<start||now<end||now-start>=90000||!hex(value.optString("observation_id"),32)||!hex(value.optString("graph_sha256"),64)
                    ||!hex(value.optString("window_set_sha256"),64))return "STALE_OBSERVATION";
            int w=value.optInt("window_id",-1),t=value.optInt("task_id_android",-1);JSONArray windows=value.optJSONArray("window_set");
            if(w<0||t<0||windows==null||windows.length()!=1)return "UNOWNED_WINDOW";JSONObject row=windows.optJSONObject(0);
            if(row==null||row.optInt("id",-1)!=w||row.optInt("display",-1)!=display||row.optInt("task",-1)!=t||row.optInt("type",-1)!=1
                    ||!pkg.equals(row.optString("package"))||!row.optBoolean("root_refreshed")||row.optInt("root_window",-1)!=w)return "UNOWNED_WINDOW";
            if(androidTask>=0&&androidTask!=t)return "ANDROID_TASK_CHANGED";if(androidTask<0)androidTask=t;return null;
        }
    }


    /** Private same-Run/thread slot, separate from any serialized audit. The
     * ordinary complete-graph dispatch/claim remains the sole input path. */
    static final class LoginReturn {
        private final Progress progress;private final Query originalQuery;private final Thread thread;
        private final String querySha,sourceObservation,sourceGraph,windowSet,nodeId,nodePath;
        private final int display,window,androidTask;private final long sourceStarted,sourceFinished,reservedAt;
        private JSONObject preparation,actualReturn;private String returnedSha;private long returnedAt=-1;
        private boolean accepted;
        private LoginReturn(Progress progress,Query query,JSONObject source,String nodeId,long now)throws Exception{
            this.progress=progress;originalQuery=query;thread=Thread.currentThread();querySha=sha(query.proof.toString());
            sourceObservation=source.getString("observation_id");sourceGraph=source.getString("graph_sha256");
            windowSet=source.getString("window_set_sha256");this.nodeId=nodeId;
            nodePath=page(source.getJSONArray("nodes"),source.getInt("window_id")).tree.byId.get(nodeId).path;
            display=source.getInt("display_id");window=source.getInt("window_id");androidTask=source.getInt("task_id_android");
            sourceStarted=source.getLong("started_elapsed_ms");sourceFinished=source.getLong("finished_elapsed_ms");reservedAt=now;
        }
        private void current(long now){
            need(Thread.currentThread()==thread&&progress.loginReturn==this&&!accepted
                    &&progress.query==originalQuery&&querySha.equals(sha(originalQuery.proof.toString()))
                    &&now>=reservedAt&&now<progress.deadline&&now-sourceStarted<90000,
                    "FLIGHT_LOGIN_RETURN_CUSTODY_OR_DEADLINE");
        }
        JSONObject prepare(String attempt,String model,long now)throws Exception{
            current(now);need(preparation==null&&attempt!=null&&attempt.matches("[0-9a-fA-F-]{36}")&&hex(model,32),
                    "FLIGHT_LOGIN_RETURN_INTENT_ONCE");
            preparation=new JSONObject().put("schema","hepta.general-flight-query-login-return.v1")
                    .put("task_id",progress.task).put("owner_sha256",progress.ownerSha).put("generation",progress.generation)
                    .put("authorization_sha256",progress.authorization).put("target_sha256",progress.target)
                    .put("query_attempt_id",originalQuery.proof.getString("actual_query_attempt_id"))
                    .put("query_receipt_sha256",originalQuery.proof.getString("actual_query_receipt_sha256"))
                    .put("query_proof_sha256",querySha).put("source_observation_id",sourceObservation)
                    .put("source_graph_sha256",sourceGraph).put("source_window_set_sha256",windowSet)
                    .put("display_id",display).put("window_id",window).put("task_id_android",androidTask)
                    .put("node_id",nodeId).put("node_path",nodePath).put("attempt_id",attempt).put("model_run_id",model)
                    .put("reserved_elapsed_ms",reservedAt).put("original_work_deadline_elapsed_ms",progress.deadline)
                    .put("maximum_return_attempts",1).put("consumed_before_preparation",true)
                    .put("navigation_only",true).put("login_or_agreement_authorized",false)
                    .put("query_replay_allowed",false).put("serialized_evidence_is_authority",false);
            return preparation;
        }
        void returned(JSONObject receipt)throws Exception{
            long ended=receipt.getLong("finished_elapsed_ms");current(ended);
            need(actualReturn==null&&preparation!=null&&receipt.opt("flight_login_return")==preparation
                    &&"hepta.general-app-action-attempt.v1".equals(receipt.optString("schema"))
                    &&"click".equals(receipt.optString("action"))&&!receipt.has("input_route")
                    &&"unchanged_complete_graph".equals(receipt.optString("target_continuity"))
                    &&Boolean.TRUE.equals(receipt.opt("accepted"))&&Boolean.TRUE.equals(receipt.opt("dispatch_attempted"))
                    &&Boolean.FALSE.equals(receipt.opt("physical_input"))&&!receipt.has("error")
                    &&Boolean.FALSE.equals(receipt.opt("requires_human_confirmation"))
                    &&receipt.has("confirmation_nonce")&&receipt.isNull("confirmation_nonce"),"FLIGHT_LOGIN_RETURN_ACTUAL_AX_RETURN");
            for(String key:new String[]{"task_id","owner_sha256","generation","authorization_sha256","target_sha256","attempt_id","model_run_id"})
                need(preparation.getString(key).equals(receipt.getString(key)),"FLIGHT_LOGIN_RETURN_"+key);
            need(sourceObservation.equals(receipt.getString("observation_id"))
                    &&sourceGraph.equals(receipt.getString("source_graph_sha256"))&&sourceGraph.equals(receipt.getString("graph_sha256"))
                    &&windowSet.equals(receipt.getString("source_window_set_sha256"))
                    &&nodeId.equals(receipt.getString("proposed_node_id"))&&nodeId.equals(receipt.getString("node_id"))
                    &&nodePath.equals(receipt.getString("node_path"))&&ended>=sourceFinished,
                    "FLIGHT_LOGIN_RETURN_ORIGINAL_TARGET");
            JSONObject last=receipt.getJSONObject("final_input_read");
            need("hepta.general-app-final-input-read.v1".equals(last.optString("schema"))
                    &&Boolean.TRUE.equals(last.opt("complete"))&&Boolean.TRUE.equals(last.opt("complete_graph_equality_required"))
                    &&"unchanged_complete_graph".equals(last.optString("target_continuity"))
                    &&sourceGraph.equals(last.getString("expected_graph_sha256"))&&sourceGraph.equals(last.getString("graph_sha256"))
                    &&windowSet.equals(last.getString("expected_window_set_sha256"))&&windowSet.equals(last.getString("window_set_sha256"))
                    &&last.getLong("started_elapsed_ms")>=reservedAt&&last.getLong("finished_elapsed_ms")>=last.getLong("started_elapsed_ms")
                    &&ended>=last.getLong("finished_elapsed_ms"),"FLIGHT_LOGIN_RETURN_COMPLETE_FINAL_GRAPH");
            for(String key:new String[]{"display_id","window_id","task_id_android"})
                need(preparation.getInt(key)==receipt.getInt(key)&&preparation.getInt(key)==last.getInt(key),"FLIGHT_LOGIN_RETURN_"+key);
            actualReturn=receipt;returnedSha=sha(receipt.toString());returnedAt=ended;
        }
        private void accept(JSONObject source,JSONObject receipt)throws Exception{
            current(receipt.getLong("finished_elapsed_ms"));
            need(actualReturn==receipt&&returnedSha!=null&&returnedSha.equals(sha(receipt.toString()))
                    &&sourceObservation.equals(source.getString("observation_id"))&&sourceGraph.equals(source.getString("graph_sha256"))
                    &&sourceStarted==source.getLong("started_elapsed_ms")&&sourceFinished==source.getLong("finished_elapsed_ms"),
                    "FLIGHT_LOGIN_RETURN_LIVE_RETURN_REQUIRED");
            accepted=true;
        }
        JSONObject evidence()throws Exception{
            JSONObject out=new JSONObject().put("schema","hepta.general-flight-query-login-return-state.v1")
                    .put("attempt_consumed",true).put("accepted",accepted).put("query_preserved",progress.query==originalQuery)
                    .put("preparation",preparation==null?JSONObject.NULL:new JSONObject(preparation.toString()))
                    .put("action_receipt_sha256",returnedSha==null?JSONObject.NULL:returnedSha)
                    .put("returned_elapsed_ms",returnedAt).put("input_replay_allowed",false);
            return out;
        }
    }

    /** A business value changed between real reads: retry observation, never
     * dispatch using the old form/calendar/result assumptions. */
    static final class InputChanged extends Exception {
        private InputChanged(String reason){super(reason);}
    }

    /** One live Run/thread and one source/prepared/final read chain. The JSON
     * below is only an audit record; reconstructing it cannot consume this object. */
    static final class InputContext {
        private final Progress progress;private final Thread thread;
        private final String sourceObservation,preparedObservation,sourceGraph,preparedGraph,windowSet,action;
        private final String sourceId,sourcePath,preparedId,preparedPath,semanticValues,semanticSha;
        private final int display,window,androidTask;
        private final long sourceStarted,sourceFinished,preparedFinished,preparedAt;
        private boolean finishIssued,consumed;private JSONObject proof;private String proofSha,finalGraph,finalId,finalPath;private long finishedAt;

        private InputContext(Progress progress,JSONObject source,JSONObject prepared,String action,
                CtripFlightFields.Node proposed,CtripFlightFields.Node selected,String semantics,long now)throws Exception {
            this.progress=progress;thread=Thread.currentThread();this.action=action;
            sourceObservation=source.getString("observation_id");preparedObservation=prepared.getString("observation_id");
            sourceGraph=source.getString("graph_sha256");preparedGraph=prepared.getString("graph_sha256");windowSet=source.getString("window_set_sha256");
            sourceId=proposed.id;sourcePath=proposed.path;preparedId=selected.id;preparedPath=selected.path;
            semanticValues=semantics;semanticSha=sha(semantics);display=source.getInt("display_id");window=source.getInt("window_id");androidTask=source.getInt("task_id_android");
            sourceStarted=source.getLong("started_elapsed_ms");sourceFinished=source.getLong("finished_elapsed_ms");preparedFinished=prepared.getLong("finished_elapsed_ms");preparedAt=now;
        }
        private void current(long now){
            need(progress.pendingInput==this&&Thread.currentThread()==thread&&!consumed&&progress.supported()
                    &&progress.display==display&&progress.androidTask==androidTask&&now>=preparedAt&&now<progress.deadline
                    &&now>=sourceStarted&&now-sourceStarted<90000,"FLIGHT_INPUT_CONTEXT_CUSTODY_OR_TIME");
        }
        JSONObject finish(JSONArray actualNodes,String actualGraph,JSONArray actualWindows,String actualWindowSet,
                int actualDisplay,int actualWindow,int actualTask,String actualId,long now)throws Exception {
            current(now);need(!finishIssued,"FLIGHT_INPUT_CONTEXT_FINAL_READ_REUSED");finishIssued=true;
            need(hex(actualGraph,64)&&windowSet.equals(actualWindowSet)&&display==actualDisplay&&window==actualWindow&&androidTask==actualTask,
                    "FLIGHT_FINAL_INPUT_BINDING");
            need(actualWindows!=null&&actualWindows.length()==1,"FLIGHT_FINAL_INPUT_WINDOW");JSONObject row=actualWindows.getJSONObject(0);
            need(row.getInt("id")==window&&row.getInt("display")==display&&row.getInt("task")==androidTask&&row.getInt("type")==1
                    &&progress.pkg.equals(row.getString("package"))&&Boolean.TRUE.equals(row.get("root_refreshed"))&&row.getInt("root_window")==window,
                    "FLIGHT_FINAL_INPUT_WINDOW");
            CtripFlightFields.Page last=page(actualNodes,actualWindow);CtripFlightFields.Node node=last.tree.byId.get(actualId);
            need(node!=null,"FLIGHT_FINAL_INPUT_NODE");sameSemantics(semanticValues,last,"FLIGHT_FIELDS_CHANGED_AT_FINAL_INPUT");
            finalGraph=actualGraph;finalId=node.id;finalPath=node.path;finishedAt=now;
            proof=new JSONObject().put("schema","hepta.general-flight-input-context.v1")
                    .put("task_id",progress.task).put("owner_sha256",progress.ownerSha).put("generation",progress.generation)
                    .put("authorization_sha256",progress.authorization).put("target_sha256",progress.target)
                    .put("source_observation_id",sourceObservation).put("prepared_observation_id",preparedObservation)
                    .put("source_graph_sha256",sourceGraph).put("prepared_graph_sha256",preparedGraph).put("final_graph_sha256",finalGraph)
                    .put("window_set_sha256",windowSet).put("display_id",display).put("window_id",window).put("task_id_android",androidTask)
                    .put("action",action).put("source_node_id",sourceId).put("source_node_path",sourcePath)
                    .put("prepared_node_id",preparedId).put("prepared_node_path",preparedPath).put("final_node_id",finalId).put("final_node_path",finalPath)
                    .put("prepared_elapsed_ms",preparedAt).put("finished_elapsed_ms",finishedAt)
                    .put("source_semantic_sha256",semanticSha).put("prepared_semantic_sha256",semanticSha).put("final_semantic_sha256",sha(semantics(last)))
                    .put("business_values",new JSONObject(semanticValues)).put("grants_action_authority",false)
                    .put("serialized_evidence_is_authority",false).put("query_submitted_or_verified",false);
            proofSha=sha(proof.toString());return proof;
        }
        private void consume(JSONObject source,JSONObject returned,CtripFlightFields.Page original)throws Exception {
            long ended=returned.getLong("finished_elapsed_ms");current(ended);
            need(finishIssued&&proof!=null&&returned.opt("flight_input_context")==proof&&proofSha.equals(sha(proof.toString())),"FLIGHT_LIVE_INPUT_CONTEXT_REQUIRED");
            need(sourceObservation.equals(source.getString("observation_id"))&&sourceGraph.equals(source.getString("graph_sha256"))
                    &&sourceStarted==source.getLong("started_elapsed_ms")&&sourceFinished==source.getLong("finished_elapsed_ms")
                    &&semanticValues.equals(semantics(original)),"FLIGHT_INPUT_SOURCE_CHANGED");
            CtripFlightFields.Node originalNode=original.tree.byId.get(sourceId);
            need(originalNode!=null&&sourcePath.equals(originalNode.path)&&action.equals(returned.getString("action"))
                    &&sourceId.equals(returned.getString("proposed_node_id"))&&preparedId.equals(returned.getString("node_id"))
                    &&preparedPath.equals(returned.getString("node_path"))&&preparedObservation.equals(returned.getString("fresh_observation_id"))
                    &&preparedGraph.equals(returned.getString("graph_sha256")),"FLIGHT_INPUT_PREPARED_RETURN_BINDING");
            JSONObject last=returned.getJSONObject("final_input_read");
            need(finalGraph.equals(last.getString("graph_sha256"))&&finalId.equals(last.getString("current_node_id"))&&finalPath.equals(last.getString("current_node_path"))
                    &&preparedFinished==last.getLong("original_observation_finished_elapsed_ms")&&last.getLong("started_elapsed_ms")>=preparedAt
                    &&finishedAt>=last.getLong("finished_elapsed_ms")&&ended>=finishedAt,"FLIGHT_INPUT_FINAL_RETURN_BINDING");
            consumed=true;
        }
    }

    private static CtripFlightFields.Page page(JSONArray nodes,int window){
        CtripFlightFields.Page p=CtripFlightFields.inspect(nodes,window);need(p.tree!=null,"FLIGHT_COMPLETE_AX_TREE_REQUIRED");return p;
    }
    private static void sameSemantics(String expected,CtripFlightFields.Page actual,String reason)throws Exception {
        if(!expected.equals(semantics(actual)))throw new InputChanged(reason);
    }
    /** Only literal business values and the mapper's validated qualifications.
     * Generated IDs/paths/bounds are retained separately in the read/target
     * receipts; unrelated siblings may change them without changing a query. */
    private static String semantics(CtripFlightFields.Page p)throws Exception {
        JSONObject out=new JSONObject().put("phase",p.phase);
        if(CtripFlightFields.FORM.equals(p.phase)){
            CtripFlightFields.Form f=p.form;
            out.put("from",value(f.from,"text")).put("to",value(f.to,"text")).put("departure_date",value(f.date,"text"))
                    .put("adults",value(f.adults,"text")).put("children",value(f.children,"text")).put("infants",value(f.infants,"text"))
                    .put("trip",value(f.trip,"description")).put("economy",value(f.economy,"description"));
        }else if(CtripFlightFields.CALENDAR.equals(p.phase)){
            JSONArray headers=new JSONArray();for(CtripFlightFields.Node n:p.calendar.allHeaders)
                headers.put(value(n,"text").put("usable_year_source",p.calendar.yearSources.contains(n.id)));
            out.put("layout",p.calendar.layout).put("headers",headers);
        }else if(CtripFlightFields.RESULTS.equals(p.phase)){
            JSONArray dates=new JSONArray();for(CtripFlightFields.DateCell d:p.dates)
                dates.put(new JSONObject().put("control",value(d.control,"description")).put("date",value(d.date,"text")).put("full_month_day",d.full));
            out.put("from",value(p.from,"text")).put("to",value(p.to,"text")).put("date_strip",dates);
        }
        return out.toString();
    }
    private static JSONObject value(CtripFlightFields.Node n,String property)throws Exception {
        return new JSONObject().put("resource",n.resource).put("class",n.clazz).put("property",property)
                .put("raw","text".equals(property)?n.text:n.description).put("selected",n.selected).put("checkable",n.checkable).put("checked",n.checked);
    }
    private static boolean dynamic(JSONObject returned){return "same_live_ax_identity_and_subtree".equals(returned.optString("target_continuity"));}
    private static void requireDynamicReturn(JSONObject source,JSONObject returned)throws Exception {
        need(!returned.has("input_route")&&Boolean.FALSE.equals(returned.get("requires_human_confirmation"))
                &&returned.has("confirmation_nonce")&&returned.isNull("confirmation_nonce")
                &&source.getString("graph_sha256").equals(returned.getString("source_graph_sha256"))
                &&source.getString("window_set_sha256").equals(returned.getString("source_window_set_sha256"))
                &&hex(returned.getString("fresh_observation_id"),32)&&!source.getString("observation_id").equals(returned.getString("fresh_observation_id"))
                &&hex(returned.getString("graph_sha256"),64)&&nodeId(returned.getString("node_id"))&&nodeId(returned.getString("proposed_node_id")),
                "FLIGHT_DYNAMIC_RETURN_BINDING");
        if("back".equals(returned.getString("action")))need(returned.getString("proposed_node_id").equals(source.getString("back_node")),"FLIGHT_DYNAMIC_BACK_BINDING");
        JSONObject last=returned.getJSONObject("final_input_read");
        need("hepta.general-app-final-input-read.v1".equals(last.getString("schema"))&&Boolean.TRUE.equals(last.get("complete"))
                &&Boolean.FALSE.equals(last.get("complete_graph_equality_required"))&&"same_live_ax_identity_and_subtree".equals(last.getString("target_continuity"))
                &&returned.getString("graph_sha256").equals(last.getString("expected_graph_sha256"))
                &&source.getString("window_set_sha256").equals(last.getString("expected_window_set_sha256"))
                &&source.getString("window_set_sha256").equals(last.getString("window_set_sha256"))
                &&returned.getString("node_id").equals(last.getString("prepared_node_id"))
                &&hex(last.getString("graph_sha256"),64)&&nodeId(last.getString("current_node_id"))
                &&last.getLong("started_elapsed_ms")>=source.getLong("finished_elapsed_ms")
                &&last.getLong("finished_elapsed_ms")>=last.getLong("started_elapsed_ms")
                &&returned.getLong("finished_elapsed_ms")>=last.getLong("finished_elapsed_ms"),"FLIGHT_DYNAMIC_FINAL_READ_BINDING");
        for(String field:new String[]{"display_id","window_id","task_id_android"})need(source.getInt(field)==last.getInt(field),"FLIGHT_DYNAMIC_FINAL_"+field);
    }
    private static boolean nodeId(String id){return id!=null&&id.matches("n[0-9]{1,4}");}

    private static final class Query {
        final String observation;final long returned;final LocalDate date;final JSONObject proof;
        Query(JSONObject before,JSONObject receipt,CtripFlightFields.Form form,LocalDate date,JSONObject year)throws Exception {
            this.date=date;observation=before.getString("observation_id");returned=receipt.getLong("finished_elapsed_ms");
            proof=new JSONObject().put("form_observation",observation).put("form_graph_sha256",before.getString("graph_sha256"))
                    .put("form",form.facts()).put("departure_date",date.toString()).put("year_proof",year)
                    .put("actual_query_attempt_id",receipt.getString("attempt_id")).put("actual_query_receipt_sha256",sha(receipt.toString()))
                    .put("query_input_route",receipt.optString("input_route","actual_ax_click")).put("query_returned_elapsed_ms",returned)
                    .put("model_reason_used_as_query_proof",false);
        }
    }

    static JSONObject prompt(JSONObject result)throws Exception {
        JSONObject p=new JSONObject();for(String key:new String[]{"supported","verified","reason","request","page_phase","form_parameters_match",
                "full_form_date_proven","proved_form_date","calendar_year_read","actual_query_accepted"})if(result.has(key))p.put(key,result.get(key));
        // Present current literal form values only for an independently recognized
        // mismatching form. This does not add an offered node or input authority.
        JSONObject form=result.optJSONObject("form"),request=result.optJSONObject("request");
        if(SCHEMA.equals(result.opt("schema"))&&Boolean.TRUE.equals(result.opt("supported"))
                &&Boolean.FALSE.equals(result.opt("verified"))&&"form".equals(result.opt("page_phase"))
                &&Boolean.TRUE.equals(result.opt("layout_supported"))
                &&"NEW_MATCHING_FORM_AND_QUERY_REQUIRED".equals(result.opt("reason"))
                &&Boolean.FALSE.equals(result.opt("form_parameters_match"))
                &&Boolean.FALSE.equals(result.opt("actual_query_accepted"))&&form!=null&&request!=null){
            JSONObject from=form.optJSONObject("from"),to=form.optJSONObject("to"),date=form.optJSONObject("departure_date");
            if(from!=null&&to!=null&&date!=null&&from.opt("raw") instanceof String&&to.opt("raw") instanceof String
                    &&date.opt("raw") instanceof String&&request.opt("from") instanceof String&&request.opt("to") instanceof String
                    &&"literal_accessibility_node_fields".equals(from.opt("source"))
                    &&"literal_accessibility_node_fields".equals(to.opt("source"))
                    &&"literal_accessibility_node_fields".equals(date.opt("source"))
                    &&(CtripFlightFields.PREFIX+"tv_depart_city").equals(from.opt("resource"))
                    &&(CtripFlightFields.PREFIX+"tv_arrival_city").equals(to.opt("resource"))
                    &&(CtripFlightFields.PREFIX+"tv_depart_date").equals(date.opt("resource"))
                    &&from.getString("raw").length()>0&&from.getString("raw").length()<=32
                    &&to.getString("raw").length()>0&&to.getString("raw").length()<=32
                    &&date.getString("raw").length()>0&&date.getString("raw").length()<=64
                    &&(!from.getString("raw").equals(request.getString("from"))||!to.getString("raw").equals(request.getString("to")))){
                p.put("current_form_values",new JSONObject().put("from",from.getString("raw")).put("to",to.getString("raw"))
                        .put("departure_date_text",date.getString("raw")).put("year_inferred",false)
                        .put("from_matches_request",from.getString("raw").equals(request.getString("from")))
                        .put("to_matches_request",to.getString("raw").equals(request.getString("to"))))
                        .put("observed_values_grant_input",false)
                        .put("next_requirement","当前机票表单的出发地或目的地尚未匹配 request。先仅使用当前 allowed_click / editable_nodes 中真实的城市或换向控件纠正路线，再用新观察确认；随后才核对完整出发日期和执行原只读查询。滚动首页或推荐区域不等于修改查询表单。当前没有可用控件时如实 partial/failure；不得猜控件、跳过日期证明、订票或付款。");
            }
        }
        return p.put("completion_rule","Match the actual route, full departure date, one adult and economy form, then use its observed query control. Read current visible result cards only; a model success report is not proof.")
                .put("year_rule","A month/day form needs the actual phone-relative date or open date picker, read its actual full year/month headers, and return to the unchanged form before querying.")
                .put("price_rule","Keep displayed price and explicit tax labels separate. Missing tax information remains unknown; never infer availability or checkout total.");
    }
    static boolean continueUnverifiedSuccess(String action,String status,JSONObject result){return "done".equals(action)&&"success".equals(status)
            &&result!=null&&result.optBoolean("supported")&&!result.optBoolean("verified");}

    private static boolean clicked(JSONObject before,JSONObject returned,CtripFlightFields.Tree tree,CtripFlightFields.Node wanted)throws Exception {
        if(!"click".equals(returned.optString("action")))return false;
        if(!"general_app_visual_v8".equals(returned.optString("input_route")))return actualAxNode(before,returned,tree)==wanted;
        need(returned.isNull("node_id")&&returned.isNull("node_path")&&before.getString("window_set_sha256").equals(returned.getString("window_set_sha256"))
                &&returned.getJSONObject("root_visual_receipt").getBoolean("ok"),"FLIGHT_VISUAL_RETURN_BINDING");
        JSONObject finalRead=returned.getJSONObject("final_input_read");need(finalRead.getBoolean("complete")
                &&before.getString("graph_sha256").equals(finalRead.getString("graph_sha256"))
                &&before.getString("window_set_sha256").equals(finalRead.getString("window_set_sha256")),"FLIGHT_VISUAL_FINAL_AX_BINDING");
        int x=returned.getInt("x"),y=returned.getInt("y");if(!contains(wanted,x,y))return false;
        for(CtripFlightFields.Node n:tree.nodes)if(n.click()&&contains(n,x,y)&&n!=wanted
                &&!n.path.startsWith(wanted.path+"/")&&!wanted.path.startsWith(n.path+"/"))return false;
        return true;
    }
    private static CtripFlightFields.Node actualAxNode(JSONObject before,JSONObject returned,CtripFlightFields.Tree tree)throws Exception {
        need(tree!=null,"FLIGHT_ACTUAL_AX_NODE");boolean changed=dynamic(returned);
        CtripFlightFields.Node n=tree.byId.get(returned.optString(changed?"proposed_node_id":"node_id",""));
        need(n!=null&&(changed||n.path.equals(returned.getString("node_path"))),"FLIGHT_RETURNED_NODE_BINDING");return n;
    }
    private static boolean contains(CtripFlightFields.Node n,int x,int y){return n.click()&&x>=n.left&&x<n.right&&y>=n.top&&y<n.bottom;}
    private static boolean later(JSONObject value,String source,long returned)throws Exception{return source!=null&&returned>=0
            &&!source.equals(value.getString("observation_id"))&&value.getLong("started_elapsed_ms")>=returned;}
    private static String taxPresentation(String status){return "explicitly_labelled_tax_inclusive".equals(status)?"页面明确标注含税价":
            "explicitly_labelled_base_fare".equals(status)?"页面明确标注票面价，税费未计入本次核验":
            "explicitly_excludes_tax_and_fees".equals(status)?"页面明确标注不含税费":"税费未明示，不称为含税价";}
    private static boolean hex(String value,int length){return value!=null&&value.matches("[0-9a-f]{"+length+"}");}
    private static Object nil(String value){return value==null?JSONObject.NULL:value;}
    private static String sha(String value){return GeneralAppContract.sha(value.getBytes(StandardCharsets.UTF_8));}
    private static void need(boolean value,String reason){if(!value)throw new IllegalArgumentException(reason);}
}
