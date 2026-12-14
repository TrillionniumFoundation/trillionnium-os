package org.trillionnium.hepta.local;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Version-specific reading of actual Ctrip native fields. A Page is neither a
 * successful query nor an action grant. NativeAppSession supplies the immutable
 * task/installed-App binding and the actual model/action/query/date chain.
 */
final class NativeCtripFlightPage {
    static final String PACKAGE=NativeAppGoal.CTRIP_PACKAGE;
    static final long VERSION_CODE=1779;
    static final String BASE_APK_SHA256="666ce1e8234682c89247d5109c5cfa36451c6e67238ee38a545c2d84c88360fa";
    // Correct full APK identity is checked by NativeAppSession; this provider
    // deliberately exposes no installed-identity override or version fallback.
    static final String HOME="ctrip_home",FORM="ctrip_single_flight_form",CALENDAR="ctrip_native_calendar";
    static final String RESULTS="ctrip_single_flight_results",OVERLAY="ctrip_research_overlay",UNAVAILABLE="unavailable";
    static final String LOGIN_REQUIRED="ctrip_login_required";
    static final String PROMOTION="ctrip_startup_promotion", CLOSE_PROMOTION="close_ctrip_startup_promotion";
    static final String LOGIN_EXIT="ctrip_exit_observed_login_once";
    static final String FIRST_LAUNCH_PRIVACY="ctrip_first_launch_privacy";
    private static final String PREFIX="ctrip.android.view:id/";
    private static final Pattern FORM_DATE=Pattern.compile("([0-9]{1,2})月([0-9]{1,2})日(今天|明天|后天|周[一二三四五六日天])");
    private static final Pattern MONTH=Pattern.compile("([0-9]{4})年([0-9]{1,2})月");
    private static final Pattern CARD=Pattern.compile("第([A-Z0-9]{2}[0-9]{3,4})航班");
    private static final Pattern AMOUNT=Pattern.compile("([1-9][0-9]{0,6}(?:\\.[0-9]{1,2})?) ?");
    private static final Pattern TIME=Pattern.compile("(?:[01][0-9]|2[0-3]):[0-5][0-9]");
    private static final Set<String> DATE_IDS=immutable("日期","前一天日期","当天日期","后一天日期");
    private static final Set<String> DATE_CONTROLS=immutable("星期, 日期, 最低价","前一天时间","当天时间","后一天时间");
    private NativeCtripFlightPage() {}

    static boolean supported(NativeAppGoal goal){return goal!=null&&NativeAppGoal.FLIGHT_RESULTS.equals(goal.kind)
            &&PACKAGE.equals(goal.packageName)&&"北京".equals(goal.fromCity)&&"上海".equals(goal.toCity)
            &&goal.adults==1&&goal.children==0&&goal.infants==0;}
    /** Read-only recognition can serve the explicit diagnostic without admitting a flight result. */
    static boolean observationSupported(NativeAppGoal goal){
        return supported(goal)||goal!=null&&goal.ctripCityProbeRequested();
    }

    static final class Form {
        final NativeAppEvidence.Node from,to,date,adults,children,infants,query,trip,economy;
        final int month,day;
        final String suffix,scopePath;
        private Form(NativeAppEvidence.Node from,NativeAppEvidence.Node to,NativeAppEvidence.Node date,
                NativeAppEvidence.Node adults,NativeAppEvidence.Node children,NativeAppEvidence.Node infants,
                NativeAppEvidence.Node query,NativeAppEvidence.Node trip,NativeAppEvidence.Node economy,int month,int day,String suffix,String scope){
            this.from=from;this.to=to;this.date=date;this.adults=adults;this.children=children;this.infants=infants;
            this.query=query;this.trip=trip;this.economy=economy;this.month=month;this.day=day;this.suffix=suffix;scopePath=scope;
        }
        LocalDate relativeDate(LocalDate actualTaskLocalDate){
            if(actualTaskLocalDate==null)return null;
            int offset="今天".equals(suffix)?0:"明天".equals(suffix)?1:"后天".equals(suffix)?2:-1;
            if(offset<0)return null;LocalDate d=actualTaskLocalDate.plusDays(offset);
            return d.getMonthValue()==month&&d.getDayOfMonth()==day?d:null;
        }
        boolean matches(LocalDate date){return date!=null&&date.getMonthValue()==month&&date.getDayOfMonth()==day;}
        Map<String,Object> evidence(){Map<String,Object> o=NativeAppEvidence.map();o.put("schema","hepta.ctrip-native-form.v1");o.put("same_form_path",scopePath);
            o.put("from",from.fact("text"));o.put("to",to.fact("text"));o.put("departure_date",date.fact("text"));
            o.put("trip_type",trip.fact("description"));o.put("cabin",economy.fact("description"));
            o.put("adults",adults.fact("text"));o.put("children",children.fact("text"));o.put("infants",infants.fact("text"));
            o.put("query_control",query.fact("text"));o.put("year_observed_in_form",false);o.put("year_must_be_proved_by_task_clock_or_observed_calendar_and_action_chain",true);return o;}
    }

    static final class DateCell {
        final NativeAppEvidence.Node control,date;
        final int month,day;
        final boolean fullMonthDay;
        private DateCell(NativeAppEvidence.Node control,NativeAppEvidence.Node date,int month,int day,boolean full){this.control=control;this.date=date;this.month=month;this.day=day;fullMonthDay=full;}
        Map<String,Object> evidence(){Map<String,Object> o=NativeAppEvidence.map();o.put("control",control.fact("description"));o.put("date",date.fact("text"));
            o.put("full_month_day_format",fullMonthDay);o.put("android_selected_claimed",false);o.put("relative_role_name_used_as_selected",false);return o;}
    }

    static final class Quote {
        final String flightNumber,departureTime,arrivalTime,departureAirport,arrivalAirport,carrier,cabin,amountDecimal,currency;
        final String observationId,frameSourceSha,wrapperPath,headerPath,fingerprint,semanticFingerprint;
        final List<String> displayTags;
        private final Map<String,Object> fields;
        private Quote(NativeAppEvidence.Frame frame,String number,NativeAppEvidence.Node wrapper,NativeAppEvidence.Node header,
                NativeAppEvidence.Node depart,NativeAppEvidence.Node arrive,NativeAppEvidence.Node depAirport,NativeAppEvidence.Node arrAirport,
                NativeAppEvidence.Node carrier,NativeAppEvidence.Node cabin,NativeAppEvidence.Node price,NativeAppEvidence.Node currency,List<NativeAppEvidence.Node> tags){
            flightNumber=number;departureTime=depart.text;arrivalTime=arrive.text;departureAirport=depAirport.text;arrivalAirport=arrAirport.text;
            this.carrier=carrier.text;this.cabin=cabin.text;Matcher match=AMOUNT.matcher(price.text);need(match.matches(),"exact displayed amount");
            amountDecimal=new BigDecimal(match.group(1)).stripTrailingZeros().toPlainString();this.currency="CNY";
            observationId=frame.observationId;frameSourceSha=frame.sourceRecordSha;wrapperPath=wrapper.path;headerPath=header.path;
            List<String> texts=new ArrayList<String>();for(NativeAppEvidence.Node n:tags)texts.add(n.text);displayTags=Collections.unmodifiableList(texts);
            Map<String,Object> f=NativeAppEvidence.map();f.put("card_wrapper",wrapper.fact("description"));f.put("card_header",header.fact("description"));
            f.put("departure_time",depart.fact("text"));f.put("arrival_time",arrive.fact("text"));f.put("departure_airport",depAirport.fact("text"));f.put("arrival_airport",arrAirport.fact("text"));
            f.put("carrier",carrier.fact("text"));f.put("cabin",cabin.fact("text"));f.put("amount",price.fact("text"));f.put("currency",currency.fact("text"));
            List<Map<String,Object>> tagEvidence=new ArrayList<Map<String,Object>>();for(NativeAppEvidence.Node n:tags)tagEvidence.add(n.fact("text"));f.put("display_tags",tagEvidence);
            fields=NativeAppEvidence.immutableMap(f);fingerprint=NativeAppEvidence.fingerprint(f);semanticFingerprint=NativeAppEvidence.fingerprint(modelView());
        }
        Map<String,Object> modelView(){Map<String,Object> o=NativeAppEvidence.map();o.put("flight_number",flightNumber);o.put("departure_time",departureTime);o.put("arrival_time",arrivalTime);
            o.put("departure_airport",departureAirport);o.put("arrival_airport",arrivalAirport);o.put("carrier_label",carrier);o.put("cabin_label",cabin);
            o.put("currency",currency);o.put("displayed_amount_decimal",amountDecimal);o.put("display_tags",displayTags);
            o.put("quote_kind","current_displayed_native_economy_card");o.put("tax_and_fee_status","not_stated_in_observed_card");
            o.put("operating_carrier_inferred",false);o.put("availability_or_checkout_price_verified",false);o.put("lowest_of_all_flights_claimed",false);return o;}
        Map<String,Object> evidence(){Map<String,Object> o=modelView();o.put("schema","hepta.ctrip-native-flight-card.v1");o.put("observation_id",observationId);
            o.put("phone_observation_record_sha256",frameSourceSha);o.put("wrapper_path",wrapperPath);o.put("header_path",headerPath);o.put("fields",fields);o.put("field_fingerprint_sha256",fingerprint);
            o.put("same_frame_and_same_card",true);o.put("query_or_task_completion_proved_by_card",false);return o;}
    }

    static final class Page {
        final NativeAppEvidence.Frame frame;
        final String phase,missing;
        final Form form;
        final NativeAppEvidence.Node homeFlight,fromHeader,toHeader,resultRoot;
        final List<DateCell> dates;
        final List<Quote> quotes;
        final List<Map<String,Object>> rejectedCards,calendarMonths;
        final boolean calendarStickyHeaderPairVerified;
        private final Set<String> calendarViewportYearSourceIds;
        private Page(NativeAppEvidence.Frame frame,String phase,String missing,Form form,NativeAppEvidence.Node home,
                NativeAppEvidence.Node from,NativeAppEvidence.Node to,NativeAppEvidence.Node root,List<DateCell> dates,List<Quote> quotes,
                List<Map<String,Object>> rejected,List<Map<String,Object>> months){
            this(frame,phase,missing,form,home,from,to,root,dates,quotes,rejected,months,false);
        }
        private Page(NativeAppEvidence.Frame frame,String phase,String missing,Form form,NativeAppEvidence.Node home,
                NativeAppEvidence.Node from,NativeAppEvidence.Node to,NativeAppEvidence.Node root,List<DateCell> dates,List<Quote> quotes,
                List<Map<String,Object>> rejected,List<Map<String,Object>> months,boolean stickyHeaderPairVerified){
            this(frame,phase,missing,form,home,from,to,root,dates,quotes,rejected,months,stickyHeaderPairVerified,null);
        }
        private Page(NativeAppEvidence.Frame frame,String phase,String missing,Form form,NativeAppEvidence.Node home,
                NativeAppEvidence.Node from,NativeAppEvidence.Node to,NativeAppEvidence.Node root,List<DateCell> dates,List<Quote> quotes,
                List<Map<String,Object>> rejected,List<Map<String,Object>> months,boolean stickyHeaderPairVerified,Set<String> viewportYearSources){
            this.frame=frame;this.phase=phase;this.missing=missing;this.form=form;homeFlight=home;fromHeader=from;toHeader=to;resultRoot=root;
            calendarStickyHeaderPairVerified=stickyHeaderPairVerified;
            calendarViewportYearSourceIds=viewportYearSources==null?null:Collections.unmodifiableSet(new TreeSet<String>(viewportYearSources));
            this.dates=Collections.unmodifiableList(new ArrayList<DateCell>(dates));this.quotes=Collections.unmodifiableList(new ArrayList<Quote>(quotes));
            rejectedCards=Collections.unmodifiableList(new ArrayList<Map<String,Object>>(rejected));calendarMonths=Collections.unmodifiableList(new ArrayList<Map<String,Object>>(months));
        }
        boolean calendarYearHeadersAdmitted(){return CALENDAR.equals(phase)&&!calendarMonths.isEmpty()
                &&(calendarMonths.size()<=3||(calendarStickyHeaderPairVerified&&calendarMonths.size()==4)
                    ||calendarViewportHeaderSequenceVerified());}
        boolean calendarViewportHeaderSequenceVerified(){return calendarViewportYearSourceIds!=null;}
        boolean calendarYearHeaderAdmitted(Map<String,Object> header){
            return calendarYearHeadersAdmitted()&&calendarMonths.contains(header)
                    &&(calendarViewportYearSourceIds==null||calendarViewportYearSourceIds.contains(header.get("node_id")));
        }
        Map<String,Object> evidence(){Map<String,Object> o=NativeAppEvidence.map();o.put("schema","hepta.ctrip-native-page.v1");o.put("phase",phase);o.put("missing",missing);o.put("frame",frame.evidence());
            o.put("provider_version_code",VERSION_CODE);o.put("package",PACKAGE);o.put("supported_route_scope","Beijing_to_Shanghai_single_adult");
            if(form!=null)o.put("form",form.evidence());if(homeFlight!=null)o.put("home_flight_control",homeFlight.fact("description"));
            if(fromHeader!=null)o.put("from_header",fromHeader.fact("text"));if(toHeader!=null)o.put("to_header",toHeader.fact("text"));
            List<Map<String,Object>> dateFacts=new ArrayList<Map<String,Object>>();for(DateCell c:dates)dateFacts.add(c.evidence());o.put("date_strip",dateFacts);
            List<Map<String,Object>> quoteFacts=new ArrayList<Map<String,Object>>();for(Quote q:quotes)quoteFacts.add(q.evidence());o.put("displayed_cards",quoteFacts);o.put("rejected_cards",rejectedCards);o.put("calendar_months",calendarMonths);
            if(calendarStickyHeaderPairVerified)o.put("calendar_header_resolution","one_same_month_sticky_and_content_pair_with_consecutive_visible_months");
            if(calendarViewportHeaderSequenceVerified()){
                o.put("calendar_header_resolution","one_sibling_title_and_consecutive_viewport_content_months");
                o.put("calendar_year_source_node_ids",new ArrayList<String>(calendarViewportYearSourceIds));
            }
            o.put("query_executed_by_this_page",false);o.put("business_verified",false);o.put("grants_tool_authority",false);return o;}
        /** Infer a bounded calendar continuation from an already proved query
         * date. Role strings such as 当天 are intentionally not used as selection.
         * Task completion additionally requires a target-date query form/action.
         */
        Map<String,LocalDate> resolvedDates(LocalDate provedQueryDate){
            if(!RESULTS.equals(phase)||provedQueryDate==null||dates.size()<3)return Collections.emptyMap();
            int selected=-1;for(int i=0;i<dates.size();i++)if(dates.get(i).fullMonthDay){if(selected>=0)return Collections.emptyMap();selected=i;}
            if(selected<0)return Collections.emptyMap();DateCell full=dates.get(selected);LocalDate selectedDate=null;
            for(int year=provedQueryDate.getYear()-1;year<=provedQueryDate.getYear()+1;year++)try{
                LocalDate d=LocalDate.of(year,full.month,full.day);
                if(Math.abs(java.time.temporal.ChronoUnit.DAYS.between(provedQueryDate,d))<=14){if(selectedDate!=null)return Collections.emptyMap();selectedDate=d;}
            }catch(DateTimeException ignored){/* no date from this year */}
            if(selectedDate==null)return Collections.emptyMap();Map<String,LocalDate> result=new LinkedHashMap<String,LocalDate>();
            for(int i=0;i<dates.size();i++){DateCell cell=dates.get(i);LocalDate d=selectedDate.plusDays(i-selected);
                if(d.getDayOfMonth()!=cell.day||(cell.fullMonthDay&&d.getMonthValue()!=cell.month))return Collections.emptyMap();
                result.put(cell.control.id,d);}
            return Collections.unmodifiableMap(result);
        }
        /** Comparison of every complete admitted card in this one actual frame.
         * Query/year/owner lifecycle is still proved by NativeAppSession; this
         * pure value grants no input and does not claim a complete market search. */
        Map<String,Object> lowestVerifiedDisplayedFare(NativeAppGoal goal,LocalDate queriedDate){
            if(goal==null||!goal.requestsLowestVerifiedDisplayedFare()||!supported(goal)
                    ||!goal.ownerSha256.equals(frame.ownerSha)||!RESULTS.equals(phase)
                    ||!goal.departureDate.equals(queriedDate)||!queriedDate.equals(displayedMonthDay(queriedDate))
                    ||!frame.metadataObserved||frame.windowType!=1||!frame.collectionComplete
                    ||frame.nodesTruncated||quotes.isEmpty())return null;
            BigDecimal minimum=null;List<String> lowest=new ArrayList<String>();
            List<Map<String,Object>> compared=new ArrayList<Map<String,Object>>();
            for(Quote q:quotes){
                if(!frame.observationId.equals(q.observationId)||!frame.sourceRecordSha.equals(q.frameSourceSha)
                        ||!"CNY".equals(q.currency))return null;
                BigDecimal amount=new BigDecimal(q.amountDecimal);
                Map<String,Object> row=NativeAppEvidence.map();
                row.put("flight_number",q.flightNumber);row.put("displayed_amount_decimal",q.amountDecimal);
                row.put("currency",q.currency);row.put("field_fingerprint_sha256",q.fingerprint);
                row.put("semantic_fingerprint_sha256",q.semanticFingerprint);
                compared.add(NativeAppEvidence.immutableMap(row));
                int order=minimum==null?-1:amount.compareTo(minimum);
                if(order<0){minimum=amount;lowest.clear();lowest.add(q.flightNumber);}
                else if(order==0)lowest.add(q.flightNumber);
            }
            Map<String,Object> out=NativeAppEvidence.map();
            out.put("schema","hepta.ctrip-verified-displayed-fare-comparison.v1");
            out.put("task_id",frame.taskId);out.put("owner_sha256",frame.ownerSha);
            out.put("execution_target_sha256",frame.targetSha);out.put("authorization_sha256",frame.authorizationSha);
            out.put("display_id",frame.displayId);out.put("window_id",frame.windowId);out.put("background_generation",frame.generation);
            out.put("observation_id",frame.observationId);out.put("phone_observation_record_sha256",frame.sourceRecordSha);
            out.put("date",queriedDate.toString());out.put("from_city",goal.fromCity);out.put("to_city",goal.toCity);
            out.put("requested_preference",goal.pricePreference);out.put("original_preference_expression",goal.pricePreferenceExpression);
            out.put("comparison_scope","all_complete_admitted_cards_in_this_observation");
            out.put("compared_cards",compared);out.put("compared_card_count",quotes.size());
            out.put("excluded_visible_card_count",rejectedCards.size());
            out.put("minimum_displayed_amount_decimal",minimum.stripTrailingZeros().toPlainString());
            out.put("currency","CNY");out.put("lowest_flight_numbers",lowest);
            out.put("price_sort_action_performed",false);out.put("all_result_pages_exhausted",false);
            out.put("lowest_of_all_flights_claimed",false);out.put("availability_or_checkout_price_verified",false);
            out.put("query_or_completion_proved_by_comparison",false);out.put("grants_tool_authority",false);
            return NativeAppEvidence.immutableMap(out);
        }
        /** Exact displayed fare strip only. This is neither a flight card nor its fare or availability. */
        Map<String,Object> calendarMinimum(NativeAppGoal goal,LocalDate queriedDate){
            if(!supported(goal)||!goal.ownerSha256.equals(frame.ownerSha)||!RESULTS.equals(phase)||!goal.departureDate.equals(queriedDate)
                    ||!queriedDate.equals(displayedMonthDay(queriedDate))||!frame.metadataObserved
                    ||frame.windowType!=1||!frame.collectionComplete||frame.nodesTruncated)return null;
            try{
                NativeAppEvidence.Node header=oneRole(frame,"头部信息:"+goal.fromCity+"到"+goal.toCity);
                NativeAppEvidence.Node date=oneRole(frame,"当天日期"),price=oneRole(frame,"当天最低价"),cell=oneRole(frame,"当天时间");
                if(!fromHeader.within(header)||!toHeader.within(header)||!header.within(resultRoot)
                        ||!goal.fromCity.equals(fromHeader.text)||!goal.toCity.equals(toHeader.text)
                        ||!queriedDate.equals(resolvedDates(queriedDate).get(cell.id))||!date.within(cell)||!price.within(cell)
                        ||!cell.className.equals(date.parentClass)||!cell.className.equals(price.parentClass)
                        ||!cell.path.equals(parent(date.path))||!cell.path.equals(parent(price.path))||date.bottom>price.top
                        ||!"android.widget.TextView".equals(date.className)||!"android.widget.TextView".equals(price.className)
                        ||!String.format(java.util.Locale.ROOT,"%02d-%02d",queriedDate.getMonthValue(),queriedDate.getDayOfMonth()).equals(date.text)
                        ||!price.text.startsWith("¥"))return null;
                Matcher amount=AMOUNT.matcher(price.text.substring(1));
                if(!amount.matches())return null;
                Map<String,Object> e=NativeAppEvidence.map();
                e.put("schema","hepta.ctrip-displayed-calendar-minimum.v1");e.put("task_id",frame.taskId);
                e.put("owner_sha256",frame.ownerSha);e.put("execution_target_sha256",frame.targetSha);
                e.put("authorization_sha256",frame.authorizationSha);e.put("display_id",frame.displayId);
                e.put("background_generation",frame.generation);e.put("observation_id",frame.observationId);
                e.put("phone_observation_record_sha256",frame.sourceRecordSha);e.put("date",queriedDate.toString());
                e.put("from",fromHeader.text);e.put("to",toHeader.text);e.put("date_cell",cell.fact("description"));
                e.put("day_label",date.fact("text"));e.put("day_price",price.fact("text"));e.put("currency_symbol","¥");
                e.put("displayed_amount",amount.group(1));e.put("flight_card_verified",false);
                return NativeAppEvidence.immutableMap(e);
            }catch(IllegalArgumentException absent){return null;}
        }
        LocalDate displayedMonthDay(LocalDate provedQueryDate){Map<String,LocalDate> resolved=resolvedDates(provedQueryDate);
            for(DateCell d:dates)if(d.fullMonthDay)return resolved.get(d.control.id);return null;}
    }

    static Page inspect(NativeAppGoal goal,NativeAppEvidence.Frame frame){
        need(frame!=null,"actual frame required");
        if(!observationSupported(goal))return empty(frame,UNAVAILABLE,"native_provider_not_admitted_for_goal");
        if(!goal.ownerSha256.equals(frame.ownerSha))return empty(frame,UNAVAILABLE,"native_frame_owner_differs");
        if(!PACKAGE.equals(frame.packageName))return empty(frame,UNAVAILABLE,"foreign_app_window");
        if(!frame.metadataObserved||frame.windowType!=1)return empty(frame,UNAVAILABLE,"actual_application_window_metadata_missing");
        if(!frame.collectionComplete||frame.nodesTruncated)return empty(frame,UNAVAILABLE,"actual_native_collection_incomplete");
        try{
            if(hasPromotionMarker(frame)){
                need(promotionClose(frame)!=null,"complete observed startup promotion required");
                return empty(frame,PROMOTION,null);
            }
            if(hasFirstLaunchPrivacyMarker(frame))return firstLaunchPrivacy(frame);
            if(hasLoginMarker(frame))return loginRequired(frame);
            // This sheet leaves the underlying native flight tree exposed. Its
            // mere presence vetoes every quote in that same observation.
            if(anyRole(frame,"列表页头部重新搜索")||anyRole(frame,"单程TripSwitcherCity")||anyRole(frame,"单程TripSwitcherDate"))
                return empty(frame,OVERLAY,"research_sheet_covers_underlying_flights");
            List<NativeAppEvidence.Node> query=findId(frame,PREFIX+"bt_submit_inquire");
            if(!query.isEmpty())return form(goal,frame);
            if(anyRole(frame,"单程列表页"))return goal.ctripCityProbeRequested()
                    ?empty(frame,UNAVAILABLE,"city_diagnostic_does_not_admit_a_flight_result"):results(goal,frame);
            List<NativeAppEvidence.Node> months=findId(frame,PREFIX+"calendar_month_title_left_tv");
            if(!months.isEmpty()){
                if(hasViewportMonthLayout(frame))return viewportCalendar(frame,months);
                if(repeatedMonthText(months)||(months.size()>3&&hasStickyMonthPath(frame,months)))
                    return stickyCalendar(frame,months);
                List<Map<String,Object>> values=new ArrayList<Map<String,Object>>();Set<String> distinct=new TreeSet<String>();
                for(NativeAppEvidence.Node n:months){Matcher m=MONTH.matcher(n.text);need(m.matches()&&distinct.add(n.text),"unambiguous actual month headers required");
                    LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),1);Map<String,Object> x=n.fact("text");x.put("year",Integer.valueOf(m.group(1)));x.put("month",Integer.valueOf(m.group(2)));values.add(x);}
                return new Page(frame,CALENDAR,"day_cells_not_exposed_by_native_provider",null,null,null,null,null,Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),values);
            }
            List<NativeAppEvidence.Node> tiles=findId(frame,PREFIX+"home_grid_flight_widget");
            if(tiles.size()==1){NativeAppEvidence.Node tile=tiles.get(0);
                if(tile.label.isEmpty())need(resourceHomeClick(frame,tile.id),"exact installed-provider home resource control required");
                else{
                    need(clickable(frame,tile),"actual home flight control required");
                    List<NativeAppEvidence.Node> labels=findText(frame,"机票");int matched=0;for(NativeAppEvidence.Node n:labels)if(n.within(tile))matched++;
                    need(matched==1,"unique same-tile flight label required");
                }
                return new Page(frame,HOME,null,null,tile,null,null,null,Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),Collections.<Map<String,Object>>emptyList());}
            return empty(frame,UNAVAILABLE,"native_page_provider_not_recognized");
        }catch(IllegalArgumentException rejected){return empty(frame,UNAVAILABLE,"native_page_fields_rejected: "+bounded(rejected.getMessage(),180));}
        catch(DateTimeException rejected){return empty(frame,UNAVAILABLE,"native_calendar_value_rejected: "+bounded(rejected.getMessage(),180));}
    }

    private static boolean hasPromotionMarker(NativeAppEvidence.Frame frame){
        boolean image=false,claim=false;
        for(NativeAppEvidence.Node node:frame.nodes){
            if((PREFIX+"sdk_dis_ad_close").equals(node.viewId))return true;
            if("0/0/1/0/0".equals(node.path)&&"广告素材".equals(node.description))image=true;
            if("0/0/1/0/1/0".equals(node.path)&&"android.widget.TextView".equals(node.className))claim=true;
        }
        return image&&claim;
    }

    // v1779 exposes a clickable fullscreen advertisement and a separate, unlabeled
    // close ImageView. Neither the parent nor either promotional label is a target.
    // Campaign copy is bounded observed data. Close identity comes from the SDK
    // resource, exact same-window layout and fresh action checks, never its wording.
    static NativeAppEvidence.Node promotionClose(NativeAppEvidence.Frame f){
        if(!PACKAGE.equals(f.packageName)||f.displayId<=0||!f.metadataObserved||f.windowType!=1
                ||!f.collectionComplete||f.nodesTruncated||f.nodes.size()!=4
                ||f.left!=0||f.top!=0||f.right!=f.width||f.bottom!=f.height)return null;
        NativeAppEvidence.Node veil=promotionNode(f,"0/0","RelativeLayout","FrameLayout","","","",true);
        NativeAppEvidence.Node close=promotionNode(f,"0/0/0","ImageView","RelativeLayout",PREFIX+"sdk_dis_ad_close","","",true);
        NativeAppEvidence.Node ad=promotionNode(f,"0/0/1/0/0","ImageView","RelativeLayout","","","广告素材",false);
        NativeAppEvidence.Node claim=promotionNode(f,"0/0/1/0/1/0","TextView","FrameLayout","",null,"",false);
        if(veil==null||close==null||ad==null||claim==null||!close.label.isEmpty()
                ||veil.left!=f.left||veil.top!=f.top||veil.right!=f.right||veil.bottom!=f.bottom
                ||!close.within(veil)||!ad.within(veil)||!claim.within(veil)
                ||close.bottom>ad.top||close.left<ad.left+(ad.right-ad.left)/2
                ||claim.left<ad.left||claim.right>ad.right||claim.top<ad.top||claim.bottom>ad.bottom)return null;
        return close;
    }
    private static NativeAppEvidence.Node promotionNode(NativeAppEvidence.Frame f,String path,String cls,String parent,
            String resource,String text,String description,boolean clickable){
        for(NativeAppEvidence.Node n:f.nodes)if(path.equals(n.path)&&f.usable(n)&&n.enabled
                &&("android.widget."+cls).equals(n.className)&&("android.widget."+parent).equals(n.parentClass)
                &&resource.equals(n.viewId)&&(text==null?!clickable&&n.text.length()<=128:text.equals(n.text))&&description.equals(n.description)
                &&n.clickable==clickable&&!n.editable&&!n.password&&!n.scrollable&&n.scrollDirections.isEmpty()
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked))return n;
        return null;
    }
    static boolean resourcePromotionCloseClick(NativeAppEvidence.Frame f,String nodeId){
        NativeAppEvidence.Node close=promotionClose(f);
        return close!=null&&close.id.equals(nodeId);
    }

    /** Classify only the complete observed v1779 first-launch modal. The body
     * is bounded AX text, not proof that the terms were read or accepted. This
     * page grants no consent, scroll, return, query or other action authority. */
    private static boolean hasFirstLaunchPrivacyMarker(NativeAppEvidence.Frame f){
        for(NativeAppEvidence.Node n:f.nodes)if("个人信息保护指引".equals(n.text)
                ||(PREFIX+"common_boot_permission_positive_btn").equals(n.viewId)
                ||(PREFIX+"common_boot_permission_negative_btn").equals(n.viewId)
                ||(PREFIX+"common_boot_permission_content_tv").equals(n.viewId))return true;
        return false;
    }
    private static Page firstLaunchPrivacy(NativeAppEvidence.Frame f){
        need(f.nodes.size()==5&&f.left>0&&f.top>0&&f.right<f.width&&f.bottom<f.height,
                "complete inset first-launch modal required");
        NativeAppEvidence.Node title=privacyNode(f,"0/1","","android.widget.TextView","个人信息保护指引",false,false);
        NativeAppEvidence.Node scroll=privacyNode(f,"0/2","","android.widget.ScrollView","",false,true);
        NativeAppEvidence.Node positive=privacyNode(f,"0/3",PREFIX+"common_boot_permission_positive_btn",
                "android.widget.TextView","同意并继续",true,false);
        NativeAppEvidence.Node negative=privacyNode(f,"0/4",PREFIX+"common_boot_permission_negative_btn",
                "android.widget.TextView","不同意",true,false);
        NativeAppEvidence.Node body=privacyNode(f,"0/2/0",PREFIX+"common_boot_permission_content_tv",
                "android.widget.TextView",null,false,false);
        need(!body.text.isEmpty()&&body.text.startsWith("感谢您使用携程旅行！")
                &&body.within(scroll)&&body.left==scroll.left&&body.top==scroll.top
                &&body.right==scroll.right&&body.bottom==scroll.bottom,
                "same observed bounded first-launch body required");
        need(title.bottom<=scroll.top&&scroll.bottom<=positive.top&&positive.bottom<=negative.top
                &&scroll.scrollDirections.equals(new TreeSet<String>(java.util.Arrays.asList("forward","down"))),
                "ordered first-launch modal anchors required");
        return empty(f,FIRST_LAUNCH_PRIVACY,"native_ctrip_first_launch_privacy_requires_preparation");
    }
    private static NativeAppEvidence.Node privacyNode(NativeAppEvidence.Frame f,String path,String id,
            String cls,String text,boolean clickable,boolean scrollable){
        NativeAppEvidence.Node found=null;
        for(NativeAppEvidence.Node n:f.nodes)if(path.equals(n.path)){
            need(found==null,"ambiguous first-launch anchor");found=n;
        }
        need(f.usable(found)&&id.equals(found.viewId)&&cls.equals(found.className)
                &&(text==null||text.equals(found.text))&&found.description.isEmpty()
                &&("0/2/0".equals(path)?"android.widget.ScrollView":"android.widget.FrameLayout").equals(found.parentClass)
                &&found.enabled&&!found.password&&!found.editable&&found.clickable==clickable&&found.scrollable==scrollable
                &&Boolean.FALSE.equals(found.selected)&&Boolean.FALSE.equals(found.checkable)&&Boolean.FALSE.equals(found.checked)
                &&(scrollable||found.scrollDirections.isEmpty()),"exact observed first-launch anchor required: "+path);
        return found;
    }

    /** Read only the observed v1779 login obstruction. Account identifiers are
     * deliberately not read. Recognition creates no login, consent, registration,
     * result authority. A separately checked return node still needs Session authority. */
    private static boolean hasLoginMarker(NativeAppEvidence.Frame f){
        for(NativeAppEvidence.Node n:f.nodes)if((PREFIX+"bLoginBtn").equals(n.viewId)
                ||(PREFIX+"tvLoginMiddle").equals(n.viewId)||(PREFIX+"tvServiceProtocolRemark").equals(n.viewId)
                ||(PREFIX+"tvLoginTitle").equals(n.viewId)||(PREFIX+"tvDoLogin").equals(n.viewId))return true;
        return false;
    }
    private static boolean hasSmsLoginMarker(NativeAppEvidence.Frame f){
        for(NativeAppEvidence.Node n:f.nodes)if((PREFIX+"tvLoginTitle").equals(n.viewId)
                ||(PREFIX+"tvDoLogin").equals(n.viewId))return true;
        return false;
    }
    private static Page loginRequired(NativeAppEvidence.Frame f){
        need(findId(f,PREFIX+"bt_submit_inquire").isEmpty()&&findId(f,PREFIX+"home_grid_flight_widget").isEmpty()
                &&findId(f,PREFIX+"calendar_month_title_left_tv").isEmpty()&&!anyRole(f,"单程列表页")
                &&!anyRole(f,"列表页头部重新搜索")&&!anyRole(f,"单程TripSwitcherCity")&&!anyRole(f,"单程TripSwitcherDate"),
                "login must not coexist with a flight form, calendar, home or result");
        if(hasSmsLoginMarker(f))return smsLoginRequired(f);
        NativeAppEvidence.Node button=loginNode(f,"bLoginBtn","android.widget.Button","本机号码一键登录","",true);
        NativeAppEvidence.Node subtitle=loginNode(f,"tvPersonalizedSubtitle","android.widget.TextView","账号安全，放心登录","",false);
        NativeAppEvidence.Node other=loginNode(f,"tvLoginMiddle","android.widget.TextView","其他登录方式","",true);
        NativeAppEvidence.Node select=loginNode(f,"rlSelectIcon","android.widget.RelativeLayout","","",true);
        NativeAppEvidence.Node icon=loginNode(f,"ivSelectIcon","android.widget.ImageView","","勾选服务协议和个人信息保护指引",false);
        NativeAppEvidence.Node remark=loginNode(f,"tvServiceProtocolRemark","android.widget.TextView","阅读并同意携程的",
                "阅读并同意携程的，服务协议和个人信息保护指引，以及《中国电信认证服务条款》，未注册手机号将自动注册",false);
        NativeAppEvidence.Node protocol=loginNode(f,"tvServiceProtocol","android.widget.TextView","《服务协议》","",true);
        NativeAppEvidence.Node privacy=loginNode(f,"tvServicePolicy","android.widget.TextView","《个人信息保护指引》","",true);
        NativeAppEvidence.Node carrier=loginNode(f,"tvCarrierServicePolicy","android.widget.TextView","《中国电信认证服务条款》","",true);
        String scope=parent(button.path);
        for(NativeAppEvidence.Node n:java.util.Arrays.asList(button,subtitle,other,select,remark,protocol,privacy,carrier))
            need(scope.equals(parent(n.path))&&"android.widget.ScrollView".equals(n.parentClass),"same observed login container required");
        need(icon.within(select)&&parent(icon.path).equals(select.path)&&select.className.equals(icon.parentClass),
                "same observed agreement indicator required");
        need(subtitle.bottom<=button.top&&button.bottom<=other.top&&other.bottom<=select.top
                &&select.right<=remark.left&&remark.right<=protocol.left&&protocol.right<=privacy.left
                &&privacy.bottom<=carrier.top,"ordered nonoverlapping login anchors required");
        return empty(f,LOGIN_REQUIRED,"native_ctrip_login_requires_user_handling");
    }
    /** The observed v1779 SMS structure is a login obstruction, never a
     * credential, consent or registration action domain. Phone field contents
     * are neither page identity nor public prompt facts. The disabled code
     * button is a structural fact; it does not become an actionable node. */
    private static Page smsLoginRequired(NativeAppEvidence.Frame f){
        for(NativeAppEvidence.Node n:f.nodes){
            need(PACKAGE.equals(n.packageName),"SMS login must remain in the actual application");
            for(String id:new String[]{"bLoginBtn","tvPersonalizedSubtitle","tvLoginMiddle","tvCarrierServicePolicy"})
                need(!(PREFIX+id).equals(n.viewId),"SMS and one-tap login layouts must not be mixed");
        }
        NativeAppEvidence.Node register=loginNode(f,"tvTitleBarRightBtn","android.widget.TextView","注册","",true);
        NativeAppEvidence.Node title=loginNode(f,"tvLoginTitle","android.widget.TextView","手机验证码登录","",false);
        NativeAppEvidence.Node subtitle=loginNode(f,"tvLoginSubTitle","android.widget.TextView","未注册手机验证后即可完成注册","",false);
        NativeAppEvidence.Node country=loginNode(f,"llCountryCode","android.widget.LinearLayout","","国家码，区号86",true);
        NativeAppEvidence.Node countryText=loginNode(f,"tvCountryCode","android.widget.TextView","+ 86","",false);
        NativeAppEvidence.Node phone=null;
        for(NativeAppEvidence.Node n:f.nodes)if(n.editable||"android.widget.EditText".equals(n.className)){
            need(phone==null,"one observed phone field required");phone=n;
        }
        requireSmsPhoneField(f,phone);
        NativeAppEvidence.Node code=null;
        for(NativeAppEvidence.Node n:f.nodes)if((PREFIX+"tvDoLogin").equals(n.viewId)){
            need(code==null,"one observed SMS code button required");code=n;
        }
        requireSmsField(f,code,PREFIX+"tvDoLogin","android.widget.TextView","获取验证码","获取验证码按钮不可用，请先输入手机号",false,false);
        NativeAppEvidence.Node left=loginNode(f,"tvLeftBtn","android.widget.TextView","账号密码登录","",true);
        NativeAppEvidence.Node right=loginNode(f,"tvRightBtn","android.widget.TextView","境外手机密码登录","",true);
        NativeAppEvidence.Node select=loginNode(f,"rlSelectIcon","android.widget.RelativeLayout","","",true);
        NativeAppEvidence.Node icon=loginNode(f,"ivSelectIcon","android.widget.ImageView","","勾选服务协议和个人信息保护指引",false);
        NativeAppEvidence.Node remark=loginNode(f,"tvServiceProtocolRemark","android.widget.TextView","阅读并同意携程的","",false);
        NativeAppEvidence.Node protocol=loginNode(f,"tvServiceProtocol","android.widget.TextView","《服务协议》","",true);
        NativeAppEvidence.Node privacy=loginNode(f,"tvServicePolicy","android.widget.TextView","《个人信息保护指引》","",true);
        String scope=parent(title.path);
        NativeAppEvidence.Node[] row={register,title,subtitle,country,phone,code,left,right,select,remark,protocol,privacy};
        int[] slots={1,2,3,4,5,6,7,8,12,13,14,16};
        for(int i=0;i<row.length;i++)need(row[i].path.equals(scope+"/"+slots[i])
                &&"android.widget.LinearLayout".equals(row[i].parentClass)&&row[i].scrollDirections.isEmpty(),
                "same observed SMS login container required");
        need(countryText.within(country)&&countryText.path.equals(country.path+"/0")&&country.className.equals(countryText.parentClass)
                &&icon.within(select)&&icon.path.equals(select.path+"/0")&&select.className.equals(icon.parentClass)&&icon.scrollDirections.isEmpty(),
                "same observed SMS country and agreement children required");
        need(register.bottom<=title.top&&title.bottom<=subtitle.top&&subtitle.bottom<=Math.min(country.top,phone.top)&&country.right<=phone.left
                &&Math.max(country.bottom,phone.bottom)<=code.top&&code.bottom<=Math.min(left.top,right.top)
                &&left.top==right.top&&left.bottom==right.bottom&&left.right<=right.left&&Math.max(left.bottom,right.bottom)<=select.top&&select.right<=remark.left
                &&remark.right<=protocol.left&&protocol.right<=privacy.left,
                "ordered nonoverlapping SMS login anchors required");
        return empty(f,LOGIN_REQUIRED,"native_ctrip_login_requires_user_handling");
    }
    /** Account contents never identify or authorize leaving the observed login page. */
    private static void requireSmsPhoneField(NativeAppEvidence.Frame f,NativeAppEvidence.Node n){
        need(f.usable(n)&&n.viewId.isEmpty()&&"android.widget.EditText".equals(n.className)
                &&n.enabled&&n.editable&&n.clickable&&!n.password&&!n.scrollable&&n.scrollDirections.isEmpty()
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked),
                "exact observed SMS phone field structure required");
    }
    private static void requireSmsField(NativeAppEvidence.Frame f,NativeAppEvidence.Node n,String id,String cls,
            String text,String description,boolean enabled,boolean editable){
        need(f.usable(n)&&id.equals(n.viewId)&&cls.equals(n.className)&&text.equals(n.text)&&description.equals(n.description)
                &&n.enabled==enabled&&n.editable==editable&&n.clickable&&!n.password&&!n.scrollable&&n.scrollDirections.isEmpty()
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked),
                "exact observed SMS code field required");
    }
    /** A current observed return control, never a coordinate or system Back fallback.
     * Missing or ambiguous controls leave the recognized login page non-actionable. */
    static NativeAppEvidence.Node loginReturnControl(Page page){
        if(page==null||!LOGIN_REQUIRED.equals(page.phase))return null;
        NativeAppEvidence.Frame f=page.frame;
        try{
            if(hasSmsLoginMarker(f))return smsLoginReturnControl(f);
            NativeAppEvidence.Node back=loginNode(f,"ivTitleBarLeftBtn","android.widget.ImageView","","返回",true);
            NativeAppEvidence.Node subtitle=loginNode(f,"tvPersonalizedSubtitle","android.widget.TextView","账号安全，放心登录","",false);
            need(parent(back.path).equals(parent(subtitle.path))&&"android.widget.ScrollView".equals(back.parentClass)
                    &&back.path.equals(parent(subtitle.path)+"/0")&&back.bottom<=subtitle.top&&back.right<=subtitle.left
                    &&"返回".equals(back.label)&&back.scrollDirections.isEmpty(),
                    "same visible top-left login return control required");
            return back;
        }catch(IllegalArgumentException unavailable){return null;}
    }
    private static NativeAppEvidence.Node smsLoginReturnControl(NativeAppEvidence.Frame f){
        smsLoginRequired(f);
        NativeAppEvidence.Node back=loginNode(f,"ivTitleBarLeftBtn","android.widget.ImageView","","",true);
        NativeAppEvidence.Node register=loginNode(f,"tvTitleBarRightBtn","android.widget.TextView","注册","",true);
        NativeAppEvidence.Node title=loginNode(f,"tvLoginTitle","android.widget.TextView","手机验证码登录","",false);
        String scope=parent(title.path);
        need(back.path.equals(scope+"/0")&&register.path.equals(scope+"/1")
                &&"android.widget.LinearLayout".equals(back.parentClass)&&back.parentClass.equals(register.parentClass)
                &&back.label.isEmpty()&&back.scrollDirections.isEmpty()&&register.scrollDirections.isEmpty()
                &&back.right<=register.left&&Math.max(back.top,register.top)<Math.min(back.bottom,register.bottom)
                &&Math.max(back.bottom,register.bottom)<=title.top&&back.left<title.left
                &&back.right<=title.right&&back.right<=f.left+(f.right-f.left)/4,
                "same observed top-left SMS login resource control required");
        return back;
    }
    /** Only this installed-version SMS layout may name its unlabelled return
     * resource. Session still requires its actual query/result chain and one
     * proposal budget; the existing NodeRef and service checks still dispatch. */
    static boolean resourceLoginReturnClick(NativeAppEvidence.Frame frame,String nodeId){
        try{
            need(frame!=null&&PACKAGE.equals(frame.packageName)&&frame.displayId>0&&frame.metadataObserved&&frame.windowType==1
                    &&frame.collectionComplete&&!frame.nodesTruncated&&hasSmsLoginMarker(frame),"complete SMS login frame required");
            Page page=loginRequired(frame);NativeAppEvidence.Node back=loginReturnControl(page);
            return back!=null&&back.id.equals(nodeId)&&back==frame.byId.get(nodeId)&&back.label.isEmpty();
        }catch(IllegalArgumentException rejected){return false;}
    }
    private static NativeAppEvidence.Node loginNode(NativeAppEvidence.Frame f,String id,String cls,String text,String description,boolean clickable){
        NativeAppEvidence.Node value=null;
        for(NativeAppEvidence.Node n:f.nodes)if((PREFIX+id).equals(n.viewId)){
            need(value==null,"ambiguous native login anchor");value=n;
        }
        need(f.usable(value)&&cls.equals(value.className)&&text.equals(value.text)&&description.equals(value.description)
                &&value.enabled&&!value.password&&!value.editable&&!value.scrollable&&value.clickable==clickable
                &&Boolean.FALSE.equals(value.selected)&&Boolean.FALSE.equals(value.checkable)&&Boolean.FALSE.equals(value.checked),
                "exact usable native login anchor required: "+id);
        return value;
    }

    /** Resolve only the observed v1779 sticky/content duplication. All original
     * header facts survive; no calendar day or coordinate capability is made.
     * Unique legacy headers retain their existing path and <=3 year-proof gate.
     */
    private static boolean repeatedMonthText(List<NativeAppEvidence.Node> months){
        Set<String> text=new TreeSet<String>();for(NativeAppEvidence.Node n:months)if(!text.add(n.text))return true;return false;
    }
    private static boolean hasStickyMonthPath(NativeAppEvidence.Frame frame,List<NativeAppEvidence.Node> months){
        List<NativeAppEvidence.Node> lists=findId(frame,PREFIX+"calendar_list");
        if(lists.size()!=1||lists.get(0).path==null||lists.get(0).path.lastIndexOf('/')<0)return false;
        String path=parent(lists.get(0).path)+"/1/0/0";
        for(NativeAppEvidence.Node n:months)if(path.equals(n.path))return true;return false;
    }
    private static LocalDate monthValue(NativeAppEvidence.Node n){
        Matcher m=MONTH.matcher(n.text);need(m.matches(),"literal complete calendar month required");
        return LocalDate.of(Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),1);
    }
    private static Page stickyCalendar(NativeAppEvidence.Frame frame,List<NativeAppEvidence.Node> months){
        need(months.size()>=3&&months.size()<=5,"bounded sticky calendar month graph required");
        int allHeaders=0;for(NativeAppEvidence.Node n:frame.nodes)if((PREFIX+"calendar_month_title_left_tv").equals(n.viewId))allHeaders++;
        need(allHeaders==months.size(),"no unusable or foreign calendar header may be ignored");
        NativeAppEvidence.Node list=oneId(frame,PREFIX+"calendar_list");
        need("android.widget.ListView".equals(list.className)&&"android.widget.FrameLayout".equals(list.parentClass)
                &&list.enabled&&list.scrollable&&!list.editable&&!list.password&&list.path.endsWith("/0"),"actual enabled calendar list required");
        String stickyPath=parent(list.path)+"/1/0/0";
        List<NativeAppEvidence.Node> content=new ArrayList<NativeAppEvidence.Node>();NativeAppEvidence.Node sticky=null;
        for(NativeAppEvidence.Node n:months){
            need("android.widget.TextView".equals(n.className)&&"android.widget.LinearLayout".equals(n.parentClass)
                    &&n.enabled&&!n.password&&!n.editable&&!n.clickable&&!n.scrollable&&n.description.isEmpty(),"actual plain month title required");
            monthValue(n);
            if(stickyPath.equals(n.path)){need(sticky==null,"one sticky month title required");sticky=n;}
            else{
                need(n.within(list)&&n.path.substring(list.path.length()+1).matches("(?:0|[1-9][0-9]{0,5})/0/0"),"month title must belong to the same list content row");
                content.add(n);
            }
        }
        need(sticky!=null&&content.size()>=2&&content.size()<=4,"one sticky title and bounded complete content month sequence required");
        Collections.sort(content,new Comparator<NativeAppEvidence.Node>(){public int compare(NativeAppEvidence.Node a,NativeAppEvidence.Node b){return Integer.compare(a.top,b.top);}});
        NativeAppEvidence.Node first=content.get(0);
        need(first.path.equals(list.path+"/0/0/0")&&first.text.equals(sticky.text)
                &&first.left==sticky.left&&first.right==sticky.right&&first.top==list.top
                &&first.bottom<=sticky.top&&first.bottom-first.top<sticky.bottom-sticky.top
                &&sticky.left>=list.left&&sticky.right<=list.right&&sticky.top>=list.top&&sticky.bottom<=list.bottom
                &&sticky.bottom<content.get(1).top,"same clipped first month and sibling sticky title geometry required");
        LocalDate previous=null;NativeAppEvidence.Node previousNode=null;int previousIndex=-1;
        List<Map<String,Object>> values=new ArrayList<Map<String,Object>>();
        for(NativeAppEvidence.Node n:content){
            LocalDate month=monthValue(n);String row=n.path.substring(list.path.length()+1);int index=Integer.parseInt(row.substring(0,row.indexOf('/')));
            if(previous!=null)need(previous.plusMonths(1).equals(month)&&previousNode.bottom<n.top&&index>previousIndex,"consecutive ordered content month headers required");
            Map<String,Object> x=n.fact("text");x.put("year",month.getYear());x.put("month",month.getMonthValue());
            if(n==first){Map<String,Object> pair=NativeAppEvidence.map();pair.put("schema","hepta.ctrip-sticky-month-pair.v1");
                pair.put("content_header",first.fact("text"));pair.put("sticky_header",sticky.fact("text"));pair.put("calendar_list",list.fact("description"));
                pair.put("same_literal_month",true);pair.put("same_observation",true);pair.put("day_cells_or_selected_date_inferred",false);
                x.put("sticky_header_pair",NativeAppEvidence.immutableMap(pair));}
            values.add(x);previous=month;previousNode=n;previousIndex=index;
        }
        return new Page(frame,CALENDAR,"day_cells_not_exposed_by_native_provider",null,null,null,null,null,
                Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),values,true);
    }

    /** The provider can expose one direct sibling title above its ListView,
     * followed by content headers and a clipped final header. Keep every fact,
     * but only a complete same-layout title may supply an observed year.
     * No day cell, selected date, price, model action or freshness is inferred. */
    private static boolean hasViewportMonthLayout(NativeAppEvidence.Frame frame){
        for(NativeAppEvidence.Node list:frame.nodes){
            if(!(PREFIX+"calendar_list").equals(list.viewId)||list.path==null
                    ||list.path.lastIndexOf('/')<=0)continue;
            boolean sibling=false,content=false,directTitle=false;
            for(NativeAppEvidence.Node n:frame.nodes){
                if(n.path==null)continue;
                boolean title=(PREFIX+"calendar_month_title_left_tv").equals(n.viewId);
                boolean layout=(PREFIX+"calendar_month_title_layout").equals(n.viewId);
                if(layout&&"android.widget.FrameLayout".equals(n.className)
                        &&parent(n.path).equals(parent(list.path)))sibling=true;
                if((title||layout)&&n.path.startsWith(list.path+"/"))content=true;
                if(title)for(NativeAppEvidence.Node p:frame.nodes)
                    if((PREFIX+"calendar_month_title_layout").equals(p.viewId)
                            &&"android.widget.FrameLayout".equals(p.className)&&p.path!=null
                            &&n.path.equals(p.path+"/0"))directTitle=true;
            }
            // Select this provider family by its actual sibling/content topology.
            // Ordinary content-only calendars and the existing single-title form
            // retain their previous parser; malformed members of this family fail
            // in viewportCalendar rather than falling through to a smaller count.
            if(sibling&&content&&directTitle)return true;
        }
        return false;
    }
    private static NativeAppEvidence.Node viewportNodeAt(NativeAppEvidence.Frame frame,String path){
        NativeAppEvidence.Node result=null;
        for(NativeAppEvidence.Node n:frame.nodes)if(path.equals(n.path)){
            need(result==null,"one actual viewport path required");result=n;
        }
        need(frame.usable(result),"complete usable viewport node required");return result;
    }
    private static void viewportPlainTitle(NativeAppEvidence.Node n){
        need("android.widget.TextView".equals(n.className)&&"android.widget.FrameLayout".equals(n.parentClass)
                &&n.enabled&&!n.password&&!n.editable&&!n.clickable&&!n.scrollable
                &&n.description.isEmpty()&&n.label.equals(n.text)
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked),
                "actual noninteractive viewport month title required");
        monthValue(n);
    }
    private static void viewportTitleLayout(NativeAppEvidence.Frame frame,NativeAppEvidence.Node n,String parentClass){
        need(frame.usable(n)&&(PREFIX+"calendar_month_title_layout").equals(n.viewId)
                &&"android.widget.FrameLayout".equals(n.className)&&parentClass.equals(n.parentClass)
                &&n.enabled&&n.clickable&&!n.password&&!n.editable&&!n.scrollable
                &&n.text.isEmpty()&&n.description.isEmpty()
                &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked),
                "actual same-window month-title layout required");
    }
    private static Page viewportCalendar(NativeAppEvidence.Frame frame,List<NativeAppEvidence.Node> months){
        need(months.size()>=2,"complete sibling and content month sequence required");
        int rawHeaders=0,rawLayouts=0,rawLists=0;
        for(NativeAppEvidence.Node n:frame.nodes){
            if((PREFIX+"calendar_month_title_left_tv").equals(n.viewId))rawHeaders++;
            if((PREFIX+"calendar_month_title_layout").equals(n.viewId))rawLayouts++;
            if((PREFIX+"calendar_list").equals(n.viewId))rawLists++;
        }
        need(rawHeaders==months.size()&&rawLayouts==months.size()&&rawLists==1,
                "no foreign, missing or unusable viewport calendar member may be ignored");
        NativeAppEvidence.Node list=oneId(frame,PREFIX+"calendar_list");
        need("android.widget.ListView".equals(list.className)&&"android.widget.FrameLayout".equals(list.parentClass)
                &&list.enabled&&list.scrollable&&!list.clickable&&!list.editable&&!list.password
                &&list.path!=null&&list.path.lastIndexOf('/')>0,
                "actual complete scrollable viewport list required");
        String slot=list.path.substring(list.path.lastIndexOf('/')+1);
        need(slot.matches("0|[1-9][0-9]{0,3}"),"bounded original viewport list slot required");
        String siblingPath=parent(list.path)+"/"+(Integer.parseInt(slot)+1);
        NativeAppEvidence.Node sibling=viewportNodeAt(frame,siblingPath);
        viewportTitleLayout(frame,sibling,list.parentClass);
        need(sibling.left==list.left&&sibling.right==list.right&&sibling.top==list.top
                &&sibling.bottom<list.bottom,"sibling month layout must cover only the list top");
        NativeAppEvidence.Node title=viewportNodeAt(frame,siblingPath+"/0");
        need(months.contains(title)&&title.within(sibling),"one observed sibling title required");
        viewportPlainTitle(title);
        int titleHeight=title.bottom-title.top,layoutHeight=sibling.bottom-sibling.top;
        int insetTop=title.top-sibling.top,insetBottom=sibling.bottom-title.bottom;
        need(insetTop>0&&insetBottom>0&&titleHeight>0&&sibling.label.equals(title.text),
                "complete visible sibling month title and derived label required");
        NativeAppEvidence.Node topRow=viewportNodeAt(frame,list.path+"/0");
        need(topRow.within(list)&&"android.widget.ListView".equals(topRow.parentClass)
                &&topRow.enabled&&topRow.clickable&&!topRow.editable&&!topRow.password&&!topRow.scrollable
                &&topRow.top==list.top&&topRow.bottom==sibling.bottom
                &&topRow.left>list.left&&topRow.right<list.right
                &&topRow.left-list.left==list.right-topRow.right,
                "actual aligned first content row under sibling title required");
        NativeAppEvidence.Node repeatedTopTitle=null;
        if((PREFIX+"calendar_month_title_layout").equals(topRow.viewId)){
            // At the initial scroll position v1779 can expose the complete first
            // content title underneath an identical sibling sticky title. Read
            // both original nodes and collapse only this exact same-month pair;
            // the duplicate remains in evidence and supplies no second year.
            viewportTitleLayout(frame,topRow,"android.widget.ListView");
            repeatedTopTitle=viewportNodeAt(frame,topRow.path+"/0");
            need(months.contains(repeatedTopTitle)&&repeatedTopTitle.within(topRow),
                    "actual first-row content month title required");
            viewportPlainTitle(repeatedTopTitle);
            need(repeatedTopTitle.text.equals(title.text)&&topRow.label.equals(title.text)
                    &&repeatedTopTitle.left==title.left&&repeatedTopTitle.right==title.right
                    &&repeatedTopTitle.top==title.top&&repeatedTopTitle.bottom==title.bottom,
                    "complete same-month same-geometry sticky and first content title required");
        }else{
            need("android.view.View".equals(topRow.className)&&topRow.viewId.isEmpty()
                    &&topRow.text.isEmpty()&&topRow.description.isEmpty()&&topRow.label.isEmpty(),
                    "actual anonymous first content row under sibling title required");
        }
        List<NativeAppEvidence.Node> ordered=new ArrayList<NativeAppEvidence.Node>(months);
        if(repeatedTopTitle!=null){
            need(ordered.remove(repeatedTopTitle),"complete repeated first title required");
            need(ordered.size()>=2,"distinct subsequent month header required after the repeated first title");
        }
        Collections.sort(ordered,new Comparator<NativeAppEvidence.Node>(){
            public int compare(NativeAppEvidence.Node a,NativeAppEvidence.Node b){return Integer.compare(a.top,b.top);}
        });
        need(ordered.get(0)==title,"sibling title must be first in the complete visible sequence");
        List<Map<String,Object>> values=new ArrayList<Map<String,Object>>();
        Set<String> yearSources=new TreeSet<String>();Set<Integer> monthNumbers=new TreeSet<Integer>();
        LocalDate previous=null;int previousBottom=sibling.bottom,previousRow=0;
        for(int index=0;index<ordered.size();index++){
            NativeAppEvidence.Node n=ordered.get(index);viewportPlainTitle(n);
            LocalDate observed=monthValue(n);
            need(monthNumbers.add(observed.getMonthValue()),"viewport cannot contain ambiguous repeated calendar months");
            if(previous!=null)need(previous.plusMonths(1).equals(observed),"literal consecutive viewport months required");
            NativeAppEvidence.Node layout=sibling;boolean fullyVisible=true;
            if(index>0){
                need(n.path.startsWith(list.path+"/")&&n.path.substring(list.path.length()+1).matches("(?:0|[1-9][0-9]{0,5})/0"),
                        "title must be the direct first child of an actual list content row");
                layout=viewportNodeAt(frame,parent(n.path));viewportTitleLayout(frame,layout,"android.widget.ListView");
                int row=Integer.parseInt(layout.path.substring(list.path.length()+1));
                need(row>previousRow&&layout.within(list)&&n.within(layout)
                        &&layout.left==topRow.left&&layout.right==topRow.right&&layout.top>previousBottom
                        &&n.left==title.left&&n.top-layout.top==insetTop&&layout.label.equals(n.text),
                        "ordered same-list month layouts and title geometry required");
                fullyVisible=layout.bottom-layout.top==layoutHeight&&n.bottom-n.top==titleHeight
                        &&layout.bottom-n.bottom==insetBottom;
                if(!fullyVisible)need(index==ordered.size()-1&&layout.bottom==list.bottom&&n.bottom==list.bottom
                        &&layout.bottom-layout.top<layoutHeight&&n.bottom-n.top<titleHeight
                        &&n.bottom>n.top,"only the last viewport-edge clipped title may remain as non-authorizing data");
                previousRow=row;previousBottom=layout.bottom;
            }
            Map<String,Object> x=n.fact("text");x.put("year",observed.getYear());x.put("month",observed.getMonthValue());
            x.put("viewport_month_layout",NativeAppEvidence.immutableMap(layout.fact("description")));
            x.put("calendar_year_source_fully_visible",fullyVisible);
            if(index==0){
                Map<String,Object> graph=NativeAppEvidence.map();graph.put("schema","hepta.ctrip-calendar-viewport-headers.v1");
                graph.put("calendar_list",list.fact("description"));graph.put("first_content_row",topRow.fact("description"));
                graph.put("sibling_title_layout",sibling.fact("description"));graph.put("day_cells_or_selected_date_inferred",false);
                if(repeatedTopTitle!=null){
                    graph.put("same_month_first_content_title",repeatedTopTitle.fact("text"));
                    graph.put("same_literal_month_and_title_bounds",true);
                    graph.put("repeated_title_supplies_second_year_source",false);
                }
                x.put("viewport_header_graph",NativeAppEvidence.immutableMap(graph));
            }
            values.add(NativeAppEvidence.immutableMap(x));if(fullyVisible)yearSources.add(n.id);previous=observed;
        }
        need(!yearSources.isEmpty(),"an actual complete title must supply any observed year");
        return new Page(frame,CALENDAR,"day_cells_not_exposed_by_native_provider",null,null,null,null,null,
                Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),
                values,false,yearSources);
    }

    private static Page form(NativeAppGoal goal,NativeAppEvidence.Frame frame){
        NativeAppEvidence.Node from=oneId(frame,PREFIX+"tv_depart_city"),to=oneId(frame,PREFIX+"tv_arrival_city"),date=oneId(frame,PREFIX+"tv_depart_date");
        NativeAppEvidence.Node adults=oneId(frame,PREFIX+"tv_adult_count"),children=oneId(frame,PREFIX+"tv_child_count"),infants=oneId(frame,PREFIX+"tv_baby_count"),query=oneId(frame,PREFIX+"bt_submit_inquire");
        boolean route=goal.ctripCityProbeRequested()?"北京".equals(from.text)&&"上海".equals(to.text)
                :goal.fromCity.equals(from.text)&&goal.toCity.equals(to.text);
        need(route&&"1成人".equals(adults.text)&&"0儿童".equals(children.text)&&"0婴儿".equals(infants.text),
                "observed route/passengers differ from the complete admitted form");
        need("查 询".equals(query.text)&&clickable(frame,query),"actual normal query button required");
        need(clickable(frame,date),"actual departure date control required");
        String scope=parent(parent(query.path));for(NativeAppEvidence.Node n:java.util.Arrays.asList(from,to,date,adults,children,infants))need(n.path.startsWith(scope+"/"),"query input lies outside same native form");
        NativeAppEvidence.Node trip=oneDescription(frame,"单程","android.widget.LinearLayout"),round=oneDescription(frame,"往返","android.widget.LinearLayout"),multi=oneDescription(frame,"多程","android.widget.LinearLayout");
        need(Boolean.TRUE.equals(trip.selected)&&Boolean.FALSE.equals(round.selected)&&Boolean.FALSE.equals(multi.selected)
                &&parent(trip.path).equals(parent(round.path))&&parent(trip.path).equals(parent(multi.path))
                &&trip.path.startsWith(parent(scope)+"/"),"actual single-trip selection required");
        NativeAppEvidence.Node economy=oneDescription(frame,"经济舱","android.widget.LinearLayout");need(Boolean.TRUE.equals(economy.selected)&&economy.path.startsWith(scope+"/"),"actual economy choice required");
        Matcher m=FORM_DATE.matcher(date.text);need(m.matches(),"literal visible form departure date required");
        int month=Integer.parseInt(m.group(1)),day=Integer.parseInt(m.group(2));LocalDate.of(2000,month,day);
        Form f=new Form(from,to,date,adults,children,infants,query,trip,economy,month,day,m.group(3),scope);
        return new Page(frame,FORM,null,f,null,null,null,null,Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),Collections.<Map<String,Object>>emptyList());
    }

    private static Page results(NativeAppGoal goal,NativeAppEvidence.Frame frame){
        NativeAppEvidence.Node root=oneRole(frame,"单程列表页");
        NativeAppEvidence.Node from=oneRole(frame,"列表页头部出发城市"),to=oneRole(frame,"列表页头部到达城市");
        need(from.within(root)&&to.within(root)&&goal.fromCity.equals(from.text)&&goal.toCity.equals(to.text),"actual result header route required");
        List<DateCell> dates=dateCells(frame,root);
        List<Quote> quotes=new ArrayList<Quote>();List<Map<String,Object>> rejected=new ArrayList<Map<String,Object>>();
        for(NativeAppEvidence.Node header:frame.nodes){Matcher c=CARD.matcher(header.description);
            if(!c.matches()||!header.description.equals(header.viewId)||!header.within(root))continue;
            String number=c.group(1);try{Quote quote=quote(frame,root,header,number);need(quotes.size()<8,"visible card bound exceeded");quotes.add(quote);}
            catch(IllegalArgumentException invalid){Map<String,Object> x=NativeAppEvidence.map();x.put("header",header.fact("description"));x.put("flight_number",number);x.put("reason",bounded(invalid.getMessage(),180));rejected.add(x);}
        }
        return new Page(frame,RESULTS,quotes.isEmpty()?"no_complete_admitted_economy_card":null,null,null,from,to,root,dates,quotes,rejected,Collections.<Map<String,Object>>emptyList());
    }

    private static List<DateCell> dateCells(NativeAppEvidence.Frame frame,NativeAppEvidence.Node root){
        List<DateCell> result=new ArrayList<DateCell>();Set<String> controls=new TreeSet<String>();String commonParent=null;int full=0;
        for(NativeAppEvidence.Node leaf:frame.nodes){
            if(!DATE_IDS.contains(leaf.viewId)||!leaf.viewId.equals(leaf.description)||!leaf.within(root))continue;
            NativeAppEvidence.Node control=null;
            for(NativeAppEvidence.Node n:frame.nodes)if(DATE_CONTROLS.contains(n.description)&&clickable(frame,n)&&leaf.within(n)){
                if(control==null||n.path.length()>control.path.length())control=n;
            }
            need(control!=null&&controls.add(control.id),"unique actual date control ancestor required");
            String parent=parent(control.path);if(commonParent==null)commonParent=parent;else need(commonParent.equals(parent),"date cells span different native strips");
            int month=0,day;boolean isFull=leaf.text.matches("[0-9]{2}-[0-9]{2}");
            if(isFull){month=Integer.parseInt(leaf.text.substring(0,2));day=Integer.parseInt(leaf.text.substring(3));LocalDate.of(2000,month,day);full++;}
            // The App may display 01..09; retain the original text in evidence and
            // admit only the same literal day value. Full-date and strip checks remain separate.
            else{need(leaf.text.matches("0?[1-9]|[12][0-9]|3[01]"),"literal calendar day required");day=Integer.parseInt(leaf.text);}
            result.add(new DateCell(control,leaf,month,day,isFull));
        }
        need(result.size()>=3&&result.size()<=8&&full==1,"exactly one visible full month/day in a bounded date strip required");
        Collections.sort(result,new Comparator<DateCell>(){public int compare(DateCell a,DateCell b){return Integer.compare(a.control.left,b.control.left);}});
        for(int i=1;i<result.size();i++)need(result.get(i-1).control.right<=result.get(i).control.left
                &&result.get(i-1).control.top==result.get(i).control.top&&result.get(i-1).control.bottom==result.get(i).control.bottom,"ordered nonoverlapping same-row date controls required");
        return result;
    }

    private static Quote quote(NativeAppEvidence.Frame frame,NativeAppEvidence.Node resultRoot,NativeAppEvidence.Node header,String number){
        need(clickable(frame,header),"actual flight header required");
        NativeAppEvidence.Node wrapper=null;
        for(NativeAppEvidence.Node n:frame.nodes)if("S_FLT_N_List_Flight_Label_Infor_Actual_Total".equals(n.viewId)&&n.viewId.equals(n.description)
                &&n.within(resultRoot)&&header.within(n)&&(wrapper==null||n.path.length()>wrapper.path.length()))wrapper=n;
        need(wrapper!=null,"complete flight wrapper, including sibling tag rows, required");
        int headers=0;for(NativeAppEvidence.Node n:frame.nodes)if(n.within(wrapper)&&CARD.matcher(n.description).matches()&&n.viewId.equals(n.description))headers++;
        need(headers==1,"same wrapper must contain one flight header");
        String role="第"+number+"航班";
        NativeAppEvidence.Node depart=oneCard(frame,header,role+"出发时间"),arrive=oneCard(frame,header,role+"到达时间");
        NativeAppEvidence.Node depAirport=oneCard(frame,header,role+"出发机场+航站楼"),arrAirport=oneCard(frame,header,role+"到达机场+航站楼");
        NativeAppEvidence.Node carrier=oneCard(frame,header,role+"航司信息"),cabin=oneCard(frame,header,role+"舱等信息"),price=oneCard(frame,header,role+"价格");
        need(TIME.matcher(depart.text).matches()&&TIME.matcher(arrive.text).matches(),"complete displayed flight times required");
        need(depAirport.text.matches("(?:大兴|首都)(?:T[1-9])?")&&arrAirport.text.matches("(?:浦东|虹桥)(?:T[1-9])?"),"airport labels must correspond to this admitted route");
        need(carrier.text.matches("[\\p{IsHan}]{2,8} "+number)&&cabin.text.matches("经济舱(?:[1-9](?:\\.[0-9])?折)?"),"same flight carrier and explicit economy label required");
        need(AMOUNT.matcher(price.text).matches(),"exact displayed price field required");
        NativeAppEvidence.Node currency=null;for(NativeAppEvidence.Node n:frame.nodes)if(n.within(header)&&parent(n.path).equals(parent(price.path))&&"¥".equals(n.text)){
            need(currency==null,"ambiguous same-price currency");currency=n;}
        need(currency!=null,"same price block RMB symbol required");
        List<NativeAppEvidence.Node> tags=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node n:frame.nodes)if(n.within(wrapper)){
            need(!n.text.contains("…")&&!n.description.contains("…"),"truncated flight wrapper text");
            if(n.viewId.startsWith(role+"价格标签")||n.description.startsWith(role+"价格标签"))need(n.text.isEmpty(),"restricted promotional card is not an ordinary adult quote");
            need(!n.text.matches(".*(?:新会员|新客|周岁|学生|家庭出行|亲子|儿童专享|婴儿专享|领券|券后|补贴后).*"),"card includes an unadmitted eligibility or coupon condition");
            if(!n.text.isEmpty()&&n.description.startsWith(role+"未展开的"))tags.add(n);
            if(n.description.startsWith(role)&&n.text.matches(".*(?:次日|后天|跨天|中转|经停).*"))throw new IllegalArgumentException("unimplemented date-offset or connection fields");
        }
        return new Quote(frame,number,wrapper,header,depart,arrive,depAirport,arrAirport,carrier,cabin,price,currency,tags);
    }

    /** A version-bound native adapter capability, never an inferred AX label.
     * NativeAppSession separately verifies the complete installed APK identity
     * before every observation and action. This narrow branch describes the
     * actual v1779 cold-home grid whose five image tiles expose no AX text.
     * The model must still select the exact current node with node_label="".
     */
    static boolean resourceHomeClick(NativeAppEvidence.Frame frame,String nodeId){
        try{
            need(frame!=null&&PACKAGE.equals(frame.packageName)&&frame.metadataObserved&&frame.windowType==1
                    &&frame.collectionComplete&&!frame.nodesTruncated,"complete native application frame required");
            need(!anyRole(frame,"列表页头部重新搜索")&&!anyRole(frame,"单程TripSwitcherCity")
                    &&!anyRole(frame,"单程TripSwitcherDate")&&!anyRole(frame,"单程列表页")
                    &&findId(frame,PREFIX+"bt_submit_inquire").isEmpty()
                    &&findId(frame,PREFIX+"calendar_month_title_left_tv").isEmpty(),"home-only resource capability required");
            NativeAppEvidence.Node tile=oneId(frame,PREFIX+"home_grid_flight_widget");
            need(tile.id.equals(nodeId)&&tile==frame.byId.get(nodeId)&&tile.label.isEmpty()
                    &&tile.text.isEmpty()&&tile.description.isEmpty(),"same actual empty-label flight node required");
            String pagerPath=parent(tile.path);NativeAppEvidence.Node pager=null;
            for(NativeAppEvidence.Node n:frame.nodes)if(pagerPath.equals(n.path)){
                need(pager==null,"one actual parent pager required");pager=n;
            }
            need(frame.usable(pager)&&"androidx.viewpager.widget.ViewPager".equals(pager.className)
                    &&"android.widget.FrameLayout".equals(pager.parentClass)&&pager.enabled&&!pager.password
                    &&pager.scrollable&&!pager.editable,"actual home pager required");
            String[] ids={"home_grid_hotel_widget","home_grid_flight_widget","home_grid_train_widget","home_grid_travel_widget","home_grid_strategy_widget"};
            NativeAppEvidence.Node previous=null;
            for(int i=0;i<ids.length;i++){
                NativeAppEvidence.Node n=oneId(frame,PREFIX+ids[i]);
                need(n.within(pager)&&n.path.equals(pager.path+"/"+i)&&"android.view.ViewGroup".equals(n.className)
                        &&pager.className.equals(n.parentClass)&&n.enabled&&n.clickable&&!n.editable&&!n.scrollable&&!n.password
                        &&Boolean.FALSE.equals(n.selected)&&Boolean.FALSE.equals(n.checkable)&&Boolean.FALSE.equals(n.checked),
                        "same actual enabled image-tile row required");
                if(previous!=null)need(previous.right<=n.left&&previous.top==n.top&&previous.bottom==n.bottom,
                        "ordered nonoverlapping same-row home anchors required");
                previous=n;
            }
            return true;
        }catch(IllegalArgumentException rejected){return false;}
    }

    private static NativeAppEvidence.Node oneCard(NativeAppEvidence.Frame frame,NativeAppEvidence.Node header,String role){
        List<NativeAppEvidence.Node> values=new ArrayList<NativeAppEvidence.Node>();
        for(NativeAppEvidence.Node n:frame.nodes)if(role.equals(n.viewId)&&role.equals(n.description)&&n.within(header)&&frame.usable(n))values.add(n);
        need(values.size()==1,"unique same-header field required: "+role);return values.get(0);
    }
    private static List<NativeAppEvidence.Node> findId(NativeAppEvidence.Frame f,String id){List<NativeAppEvidence.Node> r=new ArrayList<NativeAppEvidence.Node>();for(NativeAppEvidence.Node n:f.nodes)if(id.equals(n.viewId)&&f.usable(n))r.add(n);return r;}
    private static List<NativeAppEvidence.Node> findText(NativeAppEvidence.Frame f,String text){List<NativeAppEvidence.Node> r=new ArrayList<NativeAppEvidence.Node>();for(NativeAppEvidence.Node n:f.nodes)if(text.equals(n.text)&&f.usable(n))r.add(n);return r;}
    private static NativeAppEvidence.Node oneId(NativeAppEvidence.Frame f,String id){List<NativeAppEvidence.Node> r=findId(f,id);need(r.size()==1,"unique actual id required: "+id);return r.get(0);}
    private static boolean anyRole(NativeAppEvidence.Frame f,String role){for(NativeAppEvidence.Node n:f.nodes)if(role.equals(n.viewId)&&role.equals(n.description)&&f.usable(n))return true;return false;}
    private static NativeAppEvidence.Node oneRole(NativeAppEvidence.Frame f,String role){NativeAppEvidence.Node v=oneId(f,role);need(role.equals(v.description),"native role description/id mismatch");return v;}
    private static NativeAppEvidence.Node oneDescription(NativeAppEvidence.Frame f,String text,String cls){List<NativeAppEvidence.Node> r=new ArrayList<NativeAppEvidence.Node>();for(NativeAppEvidence.Node n:f.nodes)if(text.equals(n.description)&&cls.equals(n.className)&&f.usable(n))r.add(n);need(r.size()==1,"unique selected control required: "+text);return r.get(0);}
    private static boolean clickable(NativeAppEvidence.Frame f,NativeAppEvidence.Node n){return f.usable(n)&&n.enabled&&n.clickable&&!n.password&&!n.label.isEmpty();}
    private static Page empty(NativeAppEvidence.Frame f,String phase,String missing){return new Page(f,phase,missing,null,null,null,null,null,Collections.<DateCell>emptyList(),Collections.<Quote>emptyList(),Collections.<Map<String,Object>>emptyList(),Collections.<Map<String,Object>>emptyList());}
    private static String parent(String path){need(path!=null&&path.lastIndexOf('/')>=0,"actual native ancestor missing");return path.substring(0,path.lastIndexOf('/'));}
    private static String bounded(String s,int max){return s==null?"unknown":s.length()<=max?s:s.substring(0,max);}
    private static Set<String> immutable(String... values){return Collections.unmodifiableSet(new TreeSet<String>(java.util.Arrays.asList(values)));}
    private static void need(boolean yes,String why){NativeAppEvidence.need(yes,why);}
}
