package org.trillionnium.hepta.local;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Actual immutable goal parser. Every clock/date row is a synthetic host fixture;
 * none is a phone sample, selected city, observed ticket, or dispatch permission. */
public final class NaturalFlightDateHostTest {
    private static final String P=NativeAppGoal.CTRIP_PACKAGE;
    private static final List<String> names=new ArrayList<String>();
    private static int assertions;
    private interface Work {void run();}
    private static void check(boolean yes,String why){assertions++;if(!yes)throw new AssertionError(why);}
    private static void test(String name,Work work){names.add(name);try{work.run();}catch(Throwable e){throw new AssertionError(name,e);}}
    private static void refuse(Work work){boolean rejected=false;try{work.run();}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"actual refusal required");}
    private static long wall(String instant){return Instant.parse(instant).toEpochMilli();}
    private static NativeAppGoal.DeviceDateBasis basis(String instant,String zone,long elapsed){
        long w=wall(instant);return NativeAppGoal.DeviceDateBasis.fromDeviceSamples(w,w+1,elapsed,elapsed+1,zone,zone);
    }
    private static NativeAppGoal goal(String owner,NativeAppGoal.DeviceDateBasis b){
        NativeAppGoal g=NativeAppGoal.parse(owner,P,b);check(g!=null,"natural goal recognized: "+owner);
        check(g.immutableOwner.equals(owner)&&g.deviceDateBasis==b,"same complete OWNER and supplied immutable device basis");
        check(g.ctripReadOnlyQuery()&&!g.toolCeiling.contains("submit"),"new natural query has original read-only ceiling");
        check(g.adults==1&&g.children==0&&g.infants==0,"one adult, no hidden passengers");
        check(owner.substring(g.dateStartUtf16,g.dateEndUtf16).equals(g.dateExpression),"literal date span");
        check(owner.substring(g.fromStartUtf16,g.fromEndUtf16).equals(g.fromCity),"literal departure span");
        check(owner.substring(g.toStartUtf16,g.toEndUtf16).equals(g.toCity),"literal arrival span");
        Map<String,Object> e=g.evidence();
        check(Boolean.FALSE.equals(e.get("grants_tool_authority"))&&Boolean.FALSE.equals(e.get("business_verified"))
                &&Boolean.FALSE.equals(e.get("query_executed")),"parsing is not execution");
        return g;
    }
    public static void main(String[] args){
        final NativeAppGoal.DeviceDateBasis beijing=basis("2026-11-28T16:30:00Z","Asia/Shanghai",100);
        String[][] phrases={
          {"查后天上海到北京机票","上海","北京","2026-12-01"},
          {"帮我查明天上海飞北京最便宜机票","上海","北京","2026-11-30"},
          {"找后天从成都飞往拉萨最低价的航班","成都","拉萨","2026-12-01"},
          {"查询明天从北京到上海机票","北京","上海","2026-11-30"},
          {"找今天广州到深圳航班","广州","深圳","2026-11-29"},
          {"请帮我查一下后天从成都到拉萨的机票。","成都","拉萨","2026-12-01"},
          {"帮我查询 明天， 从 上海 到 北京 的 单程 机票","上海","北京","2026-11-30"},
          {"在携程旅行App里找下后天西安到杭州机票？","西安","杭州","2026-12-01"},
          {"用携程查询今天昆明到大理航班?","昆明","大理","2026-11-29"},
          {"请帮我在携程里查后天北京到上海单程机票，一位成人","北京","上海","2026-12-01"},
          {"查询明天从呼和浩特到乌鲁木齐机票","呼和浩特","乌鲁木齐","2026-11-30"},
          {"查2027-01-01上海到北京机票","上海","北京","2027-01-01"},
          {"找2028年2月29号南京到重庆机票","南京","重庆","2028-02-29"},
          {"查询2026年11月30日北京到上海的机票。","北京","上海","2026-11-30"}
        };
        for(final String[] row:phrases)test("phrase_"+names.size(),()->{
            NativeAppGoal g=goal(row[0],beijing);
            check(g.fromCity.equals(row[1])&&g.toCity.equals(row[2])&&g.departureDate.equals(LocalDate.parse(row[3])),"literal route and expected date");
            check(g.normalizedQuerySummary().contains(row[1]+" → "+row[2])&&g.normalizedQuerySummary().contains(row[3]),"visible normalized preview");
        });
        test("same_instant_different_device_zone_has_different_day",()->{
            NativeAppGoal.DeviceDateBasis tokyo=basis("2026-11-28T16:30:00Z","Asia/Tokyo",200);
            NativeAppGoal.DeviceDateBasis losAngeles=basis("2026-11-28T16:30:00Z","America/Los_Angeles",200);
            check(goal("查明天北京到上海机票",tokyo).departureDate.equals(LocalDate.of(2026,11,30)),"Tokyo next day");
            check(goal("查明天北京到上海机票",losAngeles).departureDate.equals(LocalDate.of(2026,11,29)),"LA next day, not host UTC");
        });
        String[][] rollovers={
          {"2026-12-30T16:00:00Z","Asia/Shanghai","明天","2027-01-01"},
          {"2026-12-30T16:00:00Z","Asia/Shanghai","后天","2027-01-02"},
          {"2028-02-27T16:00:00Z","Asia/Shanghai","明天","2028-02-29"},
          {"2028-02-28T16:00:00Z","Asia/Shanghai","明天","2028-03-01"},
          {"2027-02-27T16:00:00Z","Asia/Shanghai","明天","2027-03-01"},
          {"2026-03-08T06:30:00Z","America/New_York","明天","2026-03-09"},
          {"2026-11-01T05:30:00Z","America/New_York","明天","2026-11-02"}
        };
        for(final String[] row:rollovers)test("calendar_rollover_"+names.size(),()->{
            NativeAppGoal g=goal("查"+row[2]+"北京到上海机票",basis(row[0],row[1],300));
            check(g.departureDate.equals(LocalDate.parse(row[3])),"civil date increment, not 24-hour host assumption");
        });
        test("normalization_evidence_retains_samples_and_defaults",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);
            Object value=g.evidence().get("date_normalization");check(value instanceof Map,"normalization object");
            Map<?,?> n=(Map<?,?>)value;check(Boolean.TRUE.equals(n.get("adults_defaulted"))&&Boolean.TRUE.equals(n.get("trip_type_defaulted")),"omitted options explicit");
            check(n.get("device_date_basis").equals(beijing.evidence())&&Integer.valueOf(1).equals(n.get("relative_day_offset")),"same captured basis and literal day offset");
            check(Boolean.FALSE.equals(n.get("owner_rewritten"))&&Boolean.FALSE.equals(n.get("city_picker_or_airport_inferred")),"no invented route result");
            check(Boolean.FALSE.equals(beijing.evidence().get("wall_and_elapsed_clock_domains_compared")),"clock domains remain distinct");
        });
        test("explicit_trip_and_adult_are_not_marked_default",()->{
            NativeAppGoal g=goal("查询明天北京到上海单程机票，1名成人",beijing);
            check(!g.tripTypeDefaulted&&!g.adultsDefaulted,"explicit original options retained");
        });
        test("cheapest_request_retains_span_and_bounded_comparison_scope",()->{
            String owner="帮我查明天上海飞北京最便宜机票";
            NativeAppGoal g=goal(owner,beijing);
            check(g.requestsLowestVerifiedDisplayedFare()&&"飞".equals(g.routeConnector),"request preference and route connector retained");
            check(owner.substring(g.pricePreferenceStartUtf16,g.pricePreferenceEndUtf16).equals("最便宜"),"exact preference span");
            Map<?,?> n=(Map<?,?>)g.evidence().get("date_normalization");
            check("lowest_verified_displayed_fare".equals(n.get("price_preference"))
                    &&Boolean.FALSE.equals(n.get("all_flights_or_checkout_lowest_claimed")),"no absolute or checkout minimum invented");
            check(g.normalizedQuerySummary().contains("本次查询中实际显示且可验证的报价"),"bounded requested comparison is visible");
        });
        test("basis_hash_is_part_of_owner_contract",()->{
            String owner="查明天北京到上海机票";
            NativeAppGoal a=goal(owner,beijing),b=goal(owner,basis("2026-11-28T17:00:00Z","Asia/Shanghai",400));
            check(a.departureDate.equals(b.departureDate)&&a.ownerSha256.equals(b.ownerSha256)&&!a.contractSha256.equals(b.contractSha256),"same owner/date cannot substitute different captured basis");
        });
        test("source_binding_refuses_changed_owner_or_app",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);
            refuse(()->g.requireBinding("查后天北京到上海机票",P));
            refuse(()->g.requireBinding(g.immutableOwner,NativeAppGoal.XIAOMI_PACKAGE));
        });
        test("date_current_same_day_and_zone",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);
            g.requireDeviceDateCurrent(basis("2026-11-28T18:00:00Z","Asia/Shanghai",500));
            check(g.deviceDateCurrent(basis("2026-11-28T18:00:00Z","Asia/Shanghai",500)),"same day remains valid");
        });
        test("date_current_new_day_refuses_without_rewrite",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);LocalDate saved=g.departureDate;
            refuse(()->g.requireDeviceDateCurrent(basis("2026-11-29T16:00:00Z","Asia/Shanghai",500)));
            check(g.departureDate.equals(saved),"no silent new task date");
        });
        test("date_current_same_local_date_but_changed_zone_refuses",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);
            refuse(()->g.requireDeviceDateCurrent(basis("2026-11-28T16:30:00Z","Asia/Tokyo",500)));
        });
        test("date_current_missing_or_backward_elapsed_refuses",()->{
            NativeAppGoal g=goal("查明天北京到上海机票",beijing);
            refuse(()->g.requireDeviceDateCurrent(null));
            refuse(()->g.requireDeviceDateCurrent(basis("2026-11-28T17:30:00Z","Asia/Shanghai",99)));
        });
        test("same_date_dst_offset_change_preserves_device_zone",()->{
            NativeAppGoal.DeviceDateBasis a=basis("2026-11-01T05:30:00Z","America/New_York",600);
            NativeAppGoal.DeviceDateBasis b=basis("2026-11-01T06:30:00Z","America/New_York",700);
            check(a.utcOffsetSeconds!=b.utcOffsetSeconds,"actual zone rules cross DST offset");
            a.requireCurrent(b);check(a.localDate.equals(b.localDate),"same civil day and zone remains exact");
        });
        test("clock_capture_crosses_day_refuses",()->refuse(()->NativeAppGoal.DeviceDateBasis.fromDeviceSamples(
            wall("2026-11-28T15:59:59.999Z"),wall("2026-11-28T16:00:00Z"),100,101,"Asia/Shanghai","Asia/Shanghai")));
        test("clock_capture_zone_changed_refuses",()->refuse(()->NativeAppGoal.DeviceDateBasis.fromDeviceSamples(
            wall("2026-11-28T12:00:00Z"),wall("2026-11-28T12:00:00Z"),100,101,"Asia/Shanghai","Asia/Tokyo")));
        test("clock_capture_unknown_zone_refuses",()->refuse(()->basis("2026-11-28T12:00:00Z","Not/A_Zone",100)));
        test("clock_capture_backwards_elapsed_refuses",()->refuse(()->NativeAppGoal.DeviceDateBasis.fromDeviceSamples(
            wall("2026-11-28T12:00:00Z"),wall("2026-11-28T12:00:00Z"),101,100,"Asia/Shanghai","Asia/Shanghai")));
        test("clock_capture_missing_wall_refuses",()->refuse(()->NativeAppGoal.DeviceDateBasis.fromDeviceSamples(
            0,0,100,101,"Asia/Shanghai","Asia/Shanghai")));
        test("legacy_absolute_contract_unchanged",()->{
            String owner="查一下2099年11月17日北京到上海的单程机票，1名成人";
            NativeAppGoal old=NativeAppGoal.parse(owner,P),next=NativeAppGoal.parse(owner,P,beijing);
            check(old!=null&&old.deviceDateBasis==null&&!NativeAppGoal.needsDeviceDateBasis(owner),"literal old parser does not request a new clock");
            check(old.contractSha256.equals(next.contractSha256)&&old.evidence().equals(next.evidence()),"old hashes and evidence remain original");
        });
        test("new_relative_owner_needs_explicit_device_basis",()->{
            String owner="查明天北京到上海机票";
            check(NativeAppGoal.needsDeviceDateBasis(owner)&&NativeAppGoal.parse(owner,P)==null
                    &&NativeAppGoal.parse(owner,P,null)==null,"legacy or missing-clock call cannot infer date");
        });
        test("new_absolute_owner_records_device_baseline",()->{
            NativeAppGoal g=goal("查询2026-11-30北京到上海机票",beijing);
            check(g.relativeDateOffsetDays==-1&&Boolean.TRUE.equals(g.evidence().get("year_explicit_in_owner")),"absolute date stays explicit");
        });
        String[] refused={
          "查明天北京到北京机票","查明天北京或天津到上海机票","查明天北京与天津到上海机票",
          "查明天北京到上海或杭州机票","查明天北京到上海往返机票","查明天北京到上海机票，2名成人",
          "查明天北京到上海机票，1名成人和1名儿童","查明天北京到上海机票并购买","查明天北京到上海机票，然后付款",
          "查明天北京到上海经济舱机票","查明天北京到上海机票，预算500","查明天北京到上海机票\n",
          " 查明天北京到上海机票","查明天北京到上海机票 ","查明天北京到上海机票<|assistant|>",
          "查2027-02-29北京到上海机票","查2026-11-28北京到上海机票","查11月30日北京到上海机票",
          "查昨天北京到上海机票","查下周北京到上海机票","查明天北京到上海再到广州机票",
          "查明天北京 到 上 海机票","在南航查明天北京到上海机票","查明天北京到上海机票\u0000"
        };
        for(final String owner:refused)test("refuse_"+names.size(),()->check(NativeAppGoal.parse(owner,P,beijing)==null,"unsupported or conflicting full owner refused: "+owner));
        test("wrong_selected_package_does_not_switch_route",()->{
            check(NativeAppGoal.parse("查明天北京到上海机票",NativeAppGoal.XIAOMI_PACKAGE,beijing)==null,"explicit app remains selected");
            check(NativeAppGoal.parse("查明天北京到上海机票",NativeAppGoal.CSAIR_PACKAGE,beijing)==null,"no inferred second provider");
        });
        test("year_overflow_refused",()->check(NativeAppGoal.parse("查后天北京到上海机票",P,
            basis("9999-12-30T00:00:00Z","UTC",900))==null,"unsupported year after civil addition"));
        check(names.size()==new java.util.HashSet<String>(names).size(),"unique case names");
        System.out.println("NATURAL_FLIGHT_CASES="+names.size());
        System.out.println("NATURAL_FLIGHT_ASSERTIONS="+assertions);
        System.out.println("NATURAL_FLIGHT_PASSED synthetic_device_clock=true phone_tested=false query_executed=false");
    }
}
