package org.trillionnium.hepta.local;

/** A one-shot, read-only startup wait. Its carrier cannot dispatch an App action.
 * Missing/empty AX census and an origin-checked, discarded root-refresh sample
 * may wait within the same deadline. Every other exception remains a failure. */
final class GeneralAppInitialWindowReadiness {
    static final long MAX_WAIT_MS=4000L,POLL_MS=100L;
    enum Sample { MISSING_DISPLAY, EMPTY_WINDOWS, ROOT_REFRESH_STALE, READY }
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
            if(sample!=Sample.MISSING_DISPLAY&&sample!=Sample.EMPTY_WINDOWS&&sample!=Sample.ROOT_REFRESH_STALE)
                throw new IllegalStateException("GENERAL_APP_INITIAL_WINDOW_SAMPLE_UNKNOWN");
            carrier.requireCurrent();
            previous=after;
            carrier.pause(Math.min(POLL_MS,deadline-after));
        }
    }
    private GeneralAppInitialWindowReadiness(){}
}
