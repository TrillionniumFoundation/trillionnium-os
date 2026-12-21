package org.trillionnium.hepta.local;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Additional read-only admission for the original calendar-inspection observation.
 * The private caller still owns every graph, capture, event and deadline check.
 * This value cannot issue an action, identify a date, or prove an overlay absent.
 */
final class NativeCalendarInspectionPixelStability {
    static final long MIN_STABLE_MS=4000L;
    static final int MIN_CAPTURES=3,MAX_CAPTURES=32;
    private static final long MAX_REQUEST_MS=20000L,MAX_SETTLE_MS=15000L;
    private static final int MAX_PIXELS=16*1024*1024;
    enum Result { WAIT, READY }

    private final long startedElapsed,settleDeadlineElapsed,requestDeadlineElapsed;
    private final List<Map<String,Object>> samples=new ArrayList<Map<String,Object>>();
    private final Set<String> observations=new HashSet<String>();
    private String ownerBinding,stateBinding,baselineSha,failure;
    private int width,height,totalCaptures,streakCaptures,resetCount;
    private int[] baseline;
    private long firstCapture=-1,lastCapture=-1,lastChecked=-1,streakStart=-1;
    private long lastEvents=-1,boundaryBaseline=-1;
    private boolean ready,closed;

    NativeCalendarInspectionPixelStability(long startedElapsed,long settleDeadlineElapsed,
            long requestDeadlineElapsed) {
        if(startedElapsed<0||settleDeadlineElapsed<=startedElapsed
                ||requestDeadlineElapsed<settleDeadlineElapsed
                ||requestDeadlineElapsed-startedElapsed>MAX_REQUEST_MS
                ||settleDeadlineElapsed-startedElapsed>MAX_SETTLE_MS)
            throw new IllegalArgumentException("CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINES_REQUIRED");
        this.startedElapsed=startedElapsed;this.settleDeadlineElapsed=settleDeadlineElapsed;
        this.requestDeadlineElapsed=requestDeadlineElapsed;
    }

    synchronized Result sample(String observationId,long now,long capturedAt,String ownerBindingSha256,
            String stateBindingSha256,int width,int height,int[] argb,long events,
            long unknownEvents,long boundaryEvents) {
        require(!closed&&!ready,"CALENDAR_PIXEL_STABILITY_ALREADY_TERMINAL");
        require(id(observationId)&&!observations.contains(observationId),
                "CALENDAR_PIXEL_STABILITY_NEW_CAPTURE_ID_REQUIRED");
        require(totalCaptures<MAX_CAPTURES,"CALENDAR_PIXEL_STABILITY_SAMPLE_LIMIT");
        require(capturedAt>=startedElapsed&&now>=capturedAt
                &&now<settleDeadlineElapsed&&now<requestDeadlineElapsed,
                "CALENDAR_PIXEL_STABILITY_ORIGINAL_DEADLINE_EXPIRED");
        require(lastCapture<0||(capturedAt>lastCapture&&now>lastChecked&&capturedAt>=lastChecked),
                "CALENDAR_PIXEL_STABILITY_CAPTURE_CLOCK_REUSED");
        require(sha(ownerBindingSha256)&&sha(stateBindingSha256),
                "CALENDAR_PIXEL_STABILITY_COMPLETE_BINDING_REQUIRED");
        require(width>0&&height>0&&argb!=null&&(long)width*height==argb.length
                &&argb.length<=MAX_PIXELS,"CALENDAR_PIXEL_STABILITY_COMPLETE_FRAME_REQUIRED");
        require(events>=0&&unknownEvents==0&&boundaryEvents>=0,
                "CALENDAR_PIXEL_STABILITY_UNKNOWN_EVENTS");
        if(totalCaptures!=0) {
            require(ownerBinding.equals(ownerBindingSha256)&&this.width==width&&this.height==height,
                    "CALENDAR_PIXEL_STABILITY_OWNER_OR_GEOMETRY_CHANGED");
            require(boundaryEvents==boundaryBaseline,
                    "CALENDAR_PIXEL_STABILITY_BOUNDARY_CHANGED");
            require(events>=lastEvents,"CALENDAR_PIXEL_STABILITY_EVENT_CLOCK_REUSED");
        }
        boolean initial=totalCaptures==0;
        boolean sameState=!initial&&stateBinding.equals(stateBindingSha256);
        boolean samePixels=!initial&&Arrays.equals(baseline,argb);
        boolean sameEvents=!initial&&events==lastEvents;
        boolean restart=initial||!sameState||!samePixels||!sameEvents;
        if(restart) {
            if(!initial)resetCount++;
            if(baseline==null)baseline=argb.clone();
            else System.arraycopy(argb,0,baseline,0,argb.length);
            baselineSha=argbSha256(baseline);
            streakStart=capturedAt;streakCaptures=1;
        } else {
            streakCaptures++;
        }
        if(initial) {
            firstCapture=capturedAt;ownerBinding=ownerBindingSha256;
            this.width=width;this.height=height;boundaryBaseline=boundaryEvents;
        }
        stateBinding=stateBindingSha256;lastEvents=events;lastCapture=capturedAt;lastChecked=now;
        totalCaptures++;observations.add(observationId);
        long span=capturedAt-streakStart;
        ready=streakCaptures>=MIN_CAPTURES&&span>=MIN_STABLE_MS;
        Map<String,Object> row=new LinkedHashMap<String,Object>();
        row.put("observation_id",observationId);row.put("captured_elapsed_ms",capturedAt);
        row.put("checked_elapsed_ms",now);row.put("owner_binding_sha256",ownerBindingSha256);
        row.put("state_binding_sha256",stateBindingSha256);row.put("full_argb_sha256",baselineSha);
        row.put("width",width);row.put("height",height);row.put("content_events",events);
        row.put("unknown_events",unknownEvents);row.put("boundary_events",boundaryEvents);
        row.put("initial_sample",initial);row.put("pixels_equal_previous_baseline",initial?null:Boolean.valueOf(samePixels));
        row.put("state_equal_previous",initial?null:Boolean.valueOf(sameState));
        row.put("content_events_equal_previous",initial?null:Boolean.valueOf(sameEvents));
        row.put("streak_restarted",restart);row.put("streak_started_capture_elapsed_ms",streakStart);
        row.put("streak_captures",streakCaptures);row.put("streak_capture_span_ms",span);
        row.put("result",ready?"READY":"WAIT");
        samples.add(Collections.unmodifiableMap(row));
        if(ready)discardPixels(); // No old Bitmap, Graph or pixels survive publication admission.
        return ready?Result.READY:Result.WAIT;
    }

    synchronized Map<String,Object> evidence() {
        Map<String,Object> out=new LinkedHashMap<String,Object>();
        out.put("schema","hepta.native-calendar-inspection-pixel-stability.v1");
        out.put("original_request_started_elapsed_ms",startedElapsed);
        out.put("original_settle_deadline_elapsed_ms",settleDeadlineElapsed);
        out.put("original_request_deadline_elapsed_ms",requestDeadlineElapsed);
        out.put("minimum_stable_capture_span_ms",MIN_STABLE_MS);
        out.put("minimum_distinct_captures",MIN_CAPTURES);out.put("maximum_captures",MAX_CAPTURES);
        out.put("total_captures",totalCaptures);out.put("baseline_resets",resetCount);
        out.put("first_capture_elapsed_ms",firstCapture<0?null:Long.valueOf(firstCapture));
        out.put("last_capture_elapsed_ms",lastCapture<0?null:Long.valueOf(lastCapture));
        out.put("last_checked_elapsed_ms",lastChecked<0?null:Long.valueOf(lastChecked));
        out.put("stable_streak_started_capture_elapsed_ms",streakStart<0?null:Long.valueOf(streakStart));
        out.put("stable_streak_captures",streakCaptures);
        out.put("stable_capture_span_ms",lastCapture<0?0L:lastCapture-streakStart);
        out.put("complete_owned_frame_compared",true);out.put("argb_tolerance",0);
        out.put("samples",Collections.unmodifiableList(new ArrayList<Map<String,Object>>(samples)));
        out.put("pixel_stable",ready);out.put("closed",closed);out.put("failure",failure);
        out.put("retained_pixel_array",baseline!=null);
        out.put("observation_qualification_only",true);
        out.put("overlay_absence_proved",false);out.put("date_identity_proved",false);
        out.put("grants_action_authority",false);out.put("original_deadlines_extended",false);
        out.put("fresh_calendar_pixel_check_still_required",true);
        return Collections.unmodifiableMap(out);
    }

    synchronized void close() { closed=true;discardPixels(); }

    private void discardPixels() {
        if(baseline!=null) { Arrays.fill(baseline,0);baseline=null; }
    }

    private void require(boolean ok,String reason) {
        if(ok)return;
        failure=reason;closed=true;discardPixels();
        throw new IllegalStateException(reason);
    }
    private static boolean id(String value) { return value!=null&&value.matches("[0-9a-f]{32}"); }
    private static boolean sha(String value) { return value!=null&&value.matches("[0-9a-f]{64}"); }
    private static String argbSha256(int[] pixels) {
        try {
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            ByteBuffer chunk=ByteBuffer.allocate(8192);
            for(int pixel:pixels) {
                if(chunk.remaining()<4) {digest.update(chunk.array(),0,chunk.position());chunk.clear();}
                chunk.putInt(pixel);
            }
            if(chunk.position()!=0)digest.update(chunk.array(),0,chunk.position());
            byte[] bytes=digest.digest();StringBuilder out=new StringBuilder(64);
            for(byte b:bytes)out.append(Character.forDigit((b>>>4)&15,16)).append(Character.forDigit(b&15,16));
            return out.toString();
        } catch(java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("CALENDAR_PIXEL_STABILITY_SHA256_UNAVAILABLE",impossible);
        }
    }
}
