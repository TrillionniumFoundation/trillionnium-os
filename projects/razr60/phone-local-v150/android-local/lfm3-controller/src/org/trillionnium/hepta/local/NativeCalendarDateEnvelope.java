package org.trillionnium.hepta.local;

import java.io.File;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.trillionnium.hepta.background.ProfileTarget;
import org.trillionnium.hepta.background.WindowOwnership;

/** Original pixels and observed calendar facts for a separate protocol proposal.
 * This is data binding, NOT a Session Offer, current dispatch permit or date proof.
 * The future producer must additionally bind the actual NativeAppSession/Gate.
 */
final class NativeCalendarDateEnvelope {
    static final long FRESH_CAPTURE_MS=2000L;
    final NativeAppGoal goal;
    final NativeAppEvidence.Frame facts;
    final LocalInference.CurrentFrame image;
    final NativeCalendarDateProjection projection;
    final ProfileTarget profile;
    final NativeCalendarDateIntent.Rect monthRegion;
    final String pngSha256,ownerEvidenceSha256;
    final LocalDate observedMonth;
    private final File originalPath;

    private NativeCalendarDateEnvelope(NativeAppGoal goal,NativeAppEvidence.Frame facts,
            LocalInference.CurrentFrame image,ProfileTarget profile,NativeCalendarDateIntent.Rect region,
            String pngSha,String ownerEvidenceSha,LocalDate month,File path,NativeCalendarDateProjection projection){
        this.goal=goal;this.facts=facts;this.image=image;this.profile=profile;monthRegion=region;
        pngSha256=pngSha;ownerEvidenceSha256=ownerEvidenceSha;observedMonth=month;originalPath=path;this.projection=projection;
    }

    /** Actual private readback, actual CurrentFrame callback and exact complete
     * pixel Frame are mandatory. A hash-only or caller-provided byte array is not accepted.
     * A projected model input retains this complete original frame unchanged.
     */
    static NativeCalendarDateEnvelope capture(NativeAppGoal goal,NativeAppEvidence.Frame facts,
            LocalInference.CurrentFrame image,ProfileTarget profile,LocalRuntimeConfig runtime,NativeCalendarDateProtocol.Clock clock)throws Exception{
        need(clock!=null,"actual elapsed-realtime clock required");long now=clock.elapsedRealtime();
        need(runtime!=null&&runtime.nativeCalendarPixelToolsConfiguration(),
                "only the selected pinned visual tools or local-OCR text configuration can produce this proposal");
        need(NativeCtripFlightPage.supported(goal)&&goal.departureDate!=null&&facts!=null&&image!=null&&profile!=null,
                "same supported literal flight goal, pixel frame and selected profile required");
        need(profile.versionCode==NativeCtripFlightPage.VERSION_CODE&&profile.apkHashes.size()==1
                &&NativeCtripFlightPage.BASE_APK_SHA256.equals(profile.apkHashes.get("base")),"pinned installed-provider identity required");
        need(facts.capture==null&&ObservationCaptureEvidence.PIXELS.equals(facts.captureKind)
                &&facts.collectionComplete&&!facts.nodesTruncated&&facts.metadataObserved&&facts.windowType==1,
                "a complete original pixel application observation is required");
        need(goal.packageName.equals(profile.packageName)&&goal.packageName.equals(facts.packageName)
                &&goal.ownerSha256.equals(facts.ownerSha)&&goal.ownerSha256.equals(image.ownerSha256)
                &&facts.taskId.equals(image.taskId)&&facts.observationId.equals(image.observationId)
                &&facts.generation.equals(image.backgroundGeneration)&&facts.packageName.equals(image.packageName)
                &&facts.screenshotSha.equals(image.imageSha256)&&facts.displayId==image.displayId
                &&facts.windowId==image.windowId&&facts.rotation==image.rotation
                &&facts.width==image.width&&facts.height==image.height&&facts.capturedElapsedMs==image.capturedElapsedMillis,
                "CurrentFrame and original native pixel facts differ");
        need(goal.ownerSha256.equals(MobiMindContract.sha(image.taskOwnerEvidence())),
                "CurrentFrame original OWNER bytes differ from the immutable goal");
        need(facts.left>=0&&facts.top>=0&&facts.right<=image.width&&facts.bottom<=image.height,
                "window must be inside original unscaled screenshot");
        requireFresh(facts,profile,now);
        NativeCtripFlightPage.Page page=NativeCtripFlightPage.inspect(goal,facts);
        need(NativeCtripFlightPage.CALENDAR.equals(page.phase)&&page.calendarYearHeadersAdmitted()
                &&page.form==null&&page.quotes.isEmpty(),"actual bounded native calendar required");
        NativeAppEvidence.Node list=null;
        for(NativeAppEvidence.Node n:facts.nodes)if("ctrip.android.view:id/calendar_list".equals(n.viewId)){
            need(list==null,"one original calendar list required");list=n;
        }
        need(list!=null&&facts.usable(list)&&"android.widget.ListView".equals(list.className)
                &&list.enabled&&list.scrollable&&!list.editable&&!list.password,
                "actual enabled calendar list is required");
        int monthTop=-1,monthBottom=list.bottom,seen=0;
        NativeAppEvidence.Node siblingTitle=siblingMonthTitleLayout(facts,page,list);
        LocalDate month=goal.departureDate.withDayOfMonth(1);
        for(Map<String,Object> header:page.calendarMonths){
            NativeAppEvidence.Node headerNode=facts.byId.get(header.get("node_id"));
            need(headerNode!=null&&headerNode.path!=null&&list.path!=null
                    &&(headerNode.path.startsWith(list.path+"/")&&headerNode.within(list)
                        ||siblingTitle!=null&&headerNode.path.equals(siblingTitle.path+"/0")
                            &&headerNode.within(siblingTitle)),
                    "actual month title must belong to the same calendar list");
            int year=integer(header.get("year")),number=integer(header.get("month"));
            int[] bounds=bounds(header.get("bounds"));
            LocalDate observed=LocalDate.of(year,number,1);
            if(observed.equals(month)){
                need(page.calendarYearHeaderAdmitted(header),"requested month needs a complete observed year-source title");
                seen++;monthTop=Math.max(list.top,bounds[3]);
                if(siblingTitle!=null&&headerNode.path.equals(siblingTitle.path+"/0"))
                    monthTop=Math.max(monthTop,siblingTitle.bottom);
                Object sticky=header.get("sticky_header_pair");
                if(sticky instanceof Map){
                    Object h=((Map<?,?>)sticky).get("sticky_header");
                    need(h instanceof Map,"actual sticky-header evidence required");
                    monthTop=Math.max(monthTop,bounds(((Map<?,?>)h).get("bounds"))[3]);
                }
            }
        }
        need(seen==1,"requested year and month must be uniquely observed, never inferred");
        for(Map<String,Object> header:page.calendarMonths){
            LocalDate observed=LocalDate.of(integer(header.get("year")),integer(header.get("month")),1);
            int[] bounds=bounds(header.get("bounds"));
            if(!observed.equals(month)){
                need(bounds[3]<=monthTop||bounds[1]>monthTop,"another month header overlaps the target-month start");
                // The basic provider does not prove month-title ordering. Any
                // later visible header ends this month region, including an
                // unexpected earlier/same-year header below it.
                if(bounds[1]>monthTop)monthBottom=Math.min(monthBottom,bounds[1]);
            }
        }
        need(monthTop<monthBottom,"requested visible month region is empty");
        NativeCalendarDateIntent.Rect region=new NativeCalendarDateIntent.Rect(list.left,monthTop,list.right,monthBottom);
        image.requireCurrent();
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(image.image,8*1024*1024,true);
        String actual=MobiMindContract.sha(read.bytes);
        need(actual.equals(image.imageSha256),"actual private PNG bytes differ from the CurrentFrame hash");
        int[] geometry=UiVenusInputContract.png(read.bytes);
        need(geometry[0]==image.width&&geometry[1]==image.height,"original PNG geometry differs");
        read.unchangedPath();image.requireCurrent();requireFresh(facts,profile,clock.elapsedRealtime());
        return new NativeCalendarDateEnvelope(goal,facts,image,profile,region,actual,
                MobiMindContract.sha(image.taskOwnerEvidence()),month,image.image.getCanonicalFile(),null);
    }

    NativeCalendarDateEnvelope projectForModel(NativeCalendarDateProjection.Codec codec,NativeCalendarDateProtocol.Clock clock)throws Exception{
        need(projection==null&&clock!=null,"one original calendar projection and clock required");
        requireFresh(facts,profile,clock.elapsedRealtime());
        NativeCalendarDateProjection value=NativeCalendarDateProjection.create(this,codec);
        requireFresh(facts,profile,clock.elapsedRealtime());
        return new NativeCalendarDateEnvelope(goal,facts,image,profile,monthRegion,pngSha256,
                ownerEvidenceSha256,observedMonth,originalPath,value);
    }
    LocalInference.CurrentFrame modelImage(){return projection==null?image:projection.modelFrame;}
    Map<String,Object> modelPromptEvidence(){
        need(projection!=null,"production calendar prompt requires its exact lossless model projection");
        return projection.promptEvidence();
    }
    void requireUnchangedOriginal()throws Exception{readUnchangedOriginal();}
    /** Return the same completely checked private read to a synchronous
     * derivation. Its bytes carry no live ownership or dispatch authority. */
    MobiMindPrivateFiles.Read readUnchangedOriginal()throws Exception{
        image.requireCurrent();
        need(originalPath.equals(image.image.getCanonicalFile()),"original screenshot path changed");
        MobiMindPrivateFiles.Read read=MobiMindPrivateFiles.read(originalPath,8*1024*1024,true);
        need(pngSha256.equals(MobiMindContract.sha(read.bytes)),"sealed screenshot bytes changed");
        read.unchangedPath();image.requireCurrent();
        if(projection!=null)projection.requireStoredModel();
        return read;
    }
    Map<String,Object> requireFreshReplacement(NativeCalendarDateEnvelope current,long modelCompleted,NativeCalendarDateProtocol.Clock clock)throws Exception{
        return requireFreshReplacement(current,modelCompleted,clock,null,null);
    }
    Map<String,Object> requireFreshReplacement(NativeCalendarDateEnvelope current,long modelCompleted,
            NativeCalendarDateProtocol.Clock clock,NativeCalendarOcrEvidence.Grid originalOcr,
            NativeCalendarDateIntent intent)throws Exception{
        need(clock!=null,"actual elapsed-realtime clock required");
        need(current!=null&&current!=this&&current.goal==goal&&current.profile.same(profile),"same original goal/profile objects required");
        NativeAppEvidence.Frame a=facts,b=current.facts;
        need(a.taskId.equals(b.taskId)&&a.ownerSha.equals(b.ownerSha)&&a.targetSha.equals(b.targetSha)
                &&a.authorizationSha.equals(b.authorizationSha)&&a.selectionSha.equals(b.selectionSha)
                &&a.packageName.equals(b.packageName)&&a.generation.equals(b.generation)
                &&a.displayId==b.displayId&&a.windowId==b.windowId&&a.rotation==b.rotation
                &&a.width==b.width&&a.height==b.height&&a.left==b.left&&a.top==b.top&&a.right==b.right&&a.bottom==b.bottom
                &&NativeAppEvidence.sameProfileOwner(a.profileWindow,b.profileWindow),"fresh frame identity changed");
        need(!a.observationId.equals(b.observationId)&&!a.sourceRecordSha.equals(b.sourceRecordSha)
                &&!originalPath.equals(current.originalPath)&&b.capturedElapsedMs>a.capturedElapsedMs
                &&b.capturedElapsedMs>=modelCompleted,"fresh recapture after the model is mandatory; no old pixels relabelled");
        need(a.treeSha.equals(b.treeSha)&&a.stateSha.equals(b.stateSha)
                &&monthRegion.same(current.monthRegion)&&observedMonth.equals(current.observedMonth),
                "fresh complete tree, state and observed calendar geometry must remain identical");
        requireFresh(b,current.profile,clock.elapsedRealtime());current.requireUnchangedOriginal();
        Map<String,Object> compared;
        if(projection!=null)compared=projection.requireFreshPixels(current,originalOcr,intent);
        else{
            need(pngSha256.equals(current.pngSha256),"unprojected protocol still requires identical full PNG bytes");
            Map<String,Object> strict=new LinkedHashMap<String,Object>();
            strict.put("schema","hepta.native-calendar-full-pixel-comparison.v1");
            strict.put("full_screenshot_bytes_identical",true);strict.put("grants_dispatch_authority",false);
            compared=NativeAppEvidence.immutableMap(strict);
        }
        requireFresh(b,current.profile,clock.elapsedRealtime());return compared;
    }
    Map<String,Object> evidence(){
        Map<String,Object> e=new LinkedHashMap<String,Object>();e.put("schema","hepta.native-calendar-pixel-envelope.v1");
        e.put("goal_sha256",goal.contractSha256);e.put("date",goal.departureDate.toString());e.put("source_frame",facts.evidence());
        e.put("screen_sha256",pngSha256);e.put("task_owner_evidence_sha256",ownerEvidenceSha256);
        e.put("observed_calendar_month",observedMonth.toString());e.put("month_region",monthRegion.evidence());
        e.put("png_header_and_hash_verified",true);e.put("png_decode_verified_by_this_protocol",projection!=null);
        if(projection!=null)e.put("model_input_projection",projection.evidence());
        e.put("model_cell_semantics_verified",false);e.put("grants_dispatch_authority",false);return NativeAppEvidence.immutableMap(e);
    }
    private static void requireFresh(NativeAppEvidence.Frame f,ProfileTarget profile,long now){
        need(now>=f.capturedElapsedMs&&now-f.capturedElapsedMs<=FRESH_CAPTURE_MS,"fresh capture age exceeds the original two-second bound");
        NativeAppEvidence.requireProfileTarget(profile,f.profileWindow);WindowOwnership window=f.profileWindow;
        need(window!=null,"actual full-UID profile window missing");
        window.requireMatches(profile,f.generation,f.displayId,f.windowId,window.taskId,now);
    }
    /** v1779 also publishes the first visible month in the immediately following
     * sibling title layout. Admit only that complete observed graph: the top
     * layout and list have the same parent, the title is its first child, and
     * every later month remains in this list in consecutive calendar order.
     * This resolves geometry only; the original model/freshness/date proof is unchanged.
     */
    private static NativeAppEvidence.Node siblingMonthTitleLayout(NativeAppEvidence.Frame facts,
            NativeCtripFlightPage.Page page,NativeAppEvidence.Node list){
        NativeAppEvidence.Node detached=null;int count=0;
        for(Map<String,Object> header:page.calendarMonths){
            NativeAppEvidence.Node n=facts.byId.get(header.get("node_id"));
            need(n!=null&&n.path!=null&&list.path!=null,"actual calendar title path required");
            if(!n.path.startsWith(list.path+"/")){detached=n;count++;}
        }
        if(count==0)return null;
        need(count==1&&page.calendarMonths.size()>=2
                &&(page.calendarMonths.size()<=3||page.calendarViewportHeaderSequenceVerified())
                &&detached.id.equals(page.calendarMonths.get(0).get("node_id")),
                "one first visible sibling month title and bounded later content months required");
        int slash=list.path.lastIndexOf('/');
        need(slash>0,"calendar list parent path required");
        String slot=list.path.substring(slash+1);
        need(slot.matches("0|[1-9][0-9]{0,3}"),"bounded original calendar list child slot required");
        String layoutPath=list.path.substring(0,slash)+"/"+(Integer.parseInt(slot)+1);
        need(detached.path.equals(layoutPath+"/0"),"month title must be the first child of the adjacent sibling layout");
        NativeAppEvidence.Node layout=null;
        for(NativeAppEvidence.Node n:facts.nodes)if(layoutPath.equals(n.path)){
            need(layout==null,"one original sibling title layout required");layout=n;
        }
        need(layout!=null&&facts.usable(layout)&&"android.widget.FrameLayout".equals(layout.className)
                &&"ctrip.android.view:id/calendar_month_title_layout".equals(layout.viewId)
                &&layout.enabled&&layout.clickable&&!layout.editable&&!layout.password&&!layout.scrollable
                &&layout.parentClass!=null&&layout.parentClass.equals(list.parentClass)
                &&layout.left==list.left&&layout.right==list.right&&layout.top==list.top
                &&layout.bottom<=list.bottom&&layout.bottom>layout.top,
                "actual sibling month layout must cover only the same list top");
        need(facts.usable(detached)&&"android.widget.TextView".equals(detached.className)
                &&"android.widget.FrameLayout".equals(detached.parentClass)
                &&"ctrip.android.view:id/calendar_month_title_left_tv".equals(detached.viewId)
                &&detached.enabled&&!detached.clickable&&!detached.editable&&!detached.password&&!detached.scrollable
                &&detached.within(layout),"actual noninteractive sibling month title required");
        LocalDate previous=null;int previousBottom=layout.bottom;
        for(int index=0;index<page.calendarMonths.size();index++){
            Map<String,Object> header=page.calendarMonths.get(index);
            NativeAppEvidence.Node n=facts.byId.get(header.get("node_id"));
            LocalDate observed=LocalDate.of(integer(header.get("year")),integer(header.get("month")),1);
            if(index>0){
                need(previous.plusMonths(1).equals(observed)&&n.path.startsWith(list.path+"/")
                        &&n.within(list)&&n.top>=previousBottom,
                        "later visible month titles must be consecutive nonoverlapping children of the same list");
                previousBottom=n.bottom;
            }
            previous=observed;
        }
        return layout;
    }
    private static int integer(Object v){need(v instanceof Integer,"canonical integer month fact required");return ((Integer)v).intValue();}
    private static int[] bounds(Object v){need(v instanceof List&&((List<?>)v).size()==4,"actual header bounds required");
        List<?> b=(List<?>)v;return new int[]{integer(b.get(0)),integer(b.get(1)),integer(b.get(2)),integer(b.get(3))};}
    private static void need(boolean ok,String why){if(!ok)throw new IllegalArgumentException(why);}
}
