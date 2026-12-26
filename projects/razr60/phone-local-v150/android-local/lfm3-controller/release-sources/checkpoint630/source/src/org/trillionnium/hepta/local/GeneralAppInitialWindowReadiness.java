package org.trillionnium.hepta.local;

import org.json.JSONArray;
import org.json.JSONObject;

/** A one-shot, read-only startup wait. Its carrier cannot dispatch an App action.
 * Missing/empty AX census and an origin-checked, discarded root-refresh sample
 * and one owner-checked application window awaiting focus may wait within the
 * same deadline. Every other exception remains a failure. */
final class GeneralAppInitialWindowReadiness {
    static final long MAX_WAIT_MS=4000L,POLL_MS=100L;
    enum Sample { MISSING_DISPLAY, EMPTY_WINDOWS, ROOT_REFRESH_STALE, APPLICATION_FOCUS_PENDING, READY }
    /** A discard-only startup classification, never a selected window. The one
     * row must independently satisfy the ordinary window checker's complete
     * owner/root/type/task predicates before its absent focus may be awaited. */
    static boolean singleApplicationAwaitingFocus(JSONArray raw,int display,String pkg)throws Exception{
        if(raw==null||raw.length()!=1||display<=1||pkg==null)return false;
        JSONObject row=raw.getJSONObject(0);int id=row.getInt("id");
        return id>=0&&row.getInt("display")==display&&row.getInt("task")>0&&row.getInt("type")==1
                &&pkg.equals(row.getString("package"))&&row.getBoolean("root_refreshed")&&row.getInt("root_window")==id
                &&!row.getBoolean("active")&&!row.getBoolean("focused");
    }
    interface Carrier {
        long now();
        void requireCurrent()throws Exception;
        void begin(long started,long deadline)throws Exception;
        Sample read()throws Exception;
        void pause(long millis)throws Exception;
    }
    static void await(Carrier carrier,long workDeadline)throws Exception {
        carrier.requireCurrent();
        final long started=carrier.now();
        if(started<0||workDeadline<=started||started>Long.MAX_VALUE-MAX_WAIT_MS)
            throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");
        final long deadline=Math.min(workDeadline,started+MAX_WAIT_MS);
        carrier.begin(started,deadline);
        long previous=started;
        while(true){
            carrier.requireCurrent();
            long before=carrier.now();
            if(before<previous)throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_CLOCK_CHANGED");
            if(before>=deadline)throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");
            Sample sample;
            try{sample=carrier.read();}
            catch(Exception failure){carrier.requireCurrent();throw failure;}
            carrier.requireCurrent();
            long after=carrier.now();
            if(after<before)throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_CLOCK_CHANGED");
            if(after>=deadline)throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_READINESS_DEADLINE");
            if(sample==null)throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_SAMPLE_UNKNOWN");
            if(sample==Sample.READY)return;
            if(sample!=Sample.MISSING_DISPLAY&&sample!=Sample.EMPTY_WINDOWS&&sample!=Sample.ROOT_REFRESH_STALE
                    &&sample!=Sample.APPLICATION_FOCUS_PENDING)
                throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_SAMPLE_UNKNOWN");
            carrier.requireCurrent();
            previous=after;
            carrier.pause(Math.min(POLL_MS,deadline-after));
        }
    }
    private GeneralAppInitialWindowReadiness(){}
}
