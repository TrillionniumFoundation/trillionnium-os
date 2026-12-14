package org.trillionnium.hepta.local;

import java.util.Objects;

/** Bounded stability of the complete observed graph; never authorizes an effect. */
public final class ObservationStabilityGate {
    // Retries share the original caller deadline; this cap never grants a new observation window.
    // Actual managed-App censuses require about 1.0-1.7 s each.
    // Allow a stable pair after a discarded capture, then reserve two
    // fresh full graphs plus PNG work. Task/lease clocks never renew.
    public static final long SAMPLE_GAP_MS=200, SETTLE_LIMIT_MS=15000,
            CAPTURE_MARGIN_MS=5000, TOTAL_LIMIT_MS=SETTLE_LIMIT_MS+CAPTURE_MARGIN_MS;
    public enum Result { WAIT, READY, EXPIRED, CANCELLED }

    /** One total observation budget, clipped to the task. Capture/retry never renews it. */
    public static long requestDeadline(long started,long taskDeadline){
        if(started<0||taskDeadline<0)throw new IllegalArgumentException("elapsed deadlines required");
        long end=started>Long.MAX_VALUE-TOTAL_LIMIT_MS?Long.MAX_VALUE:started+TOTAL_LIMIT_MS;
        return Math.min(end,taskDeadline);
    }


    // A separately admitted first Xiaomi read receives this budget before any sampling.
    // These pure clock values grant no observation, input or ownership authority.
    static final long INITIAL_XIAOMI_TOTAL_MS=20000, INITIAL_XIAOMI_SETTLE_MS=18000,
            INITIAL_XIAOMI_CAPTURE_MS=2000, INITIAL_LEASE_CLEANUP_RESERVE_MS=60000;
    static long initialXiaomiRequestDeadline(long firstInitialStart,long taskDeadline,long leaseExpiry){
        if(firstInitialStart<0||taskDeadline<0||leaseExpiry<INITIAL_LEASE_CLEANUP_RESERVE_MS)
            throw new IllegalArgumentException("original elapsed clocks required");
        long cap=firstInitialStart>Long.MAX_VALUE-INITIAL_XIAOMI_TOTAL_MS?Long.MAX_VALUE:firstInitialStart+INITIAL_XIAOMI_TOTAL_MS;
        long end=Math.min(cap,Math.min(taskDeadline,leaseExpiry-INITIAL_LEASE_CLEANUP_RESERVE_MS));
        if(end<=firstInitialStart||end-firstInitialStart<=INITIAL_XIAOMI_CAPTURE_MS)
            throw new IllegalArgumentException("initial read cannot consume its capture or lease cleanup reserve");
        return end;
    }
    static ObservationStabilityGate initialXiaomi(long firstInitialStart,long requestStarted,long requestDeadline,
                                                  long taskDeadline,long leaseExpiry){
        long end=initialXiaomiRequestDeadline(firstInitialStart,taskDeadline,leaseExpiry);
        long settleCap=firstInitialStart>Long.MAX_VALUE-INITIAL_XIAOMI_SETTLE_MS?Long.MAX_VALUE:firstInitialStart+INITIAL_XIAOMI_SETTLE_MS;
        long settle=Math.min(settleCap,end-INITIAL_XIAOMI_CAPTURE_MS);
        if(requestDeadline!=end||requestStarted<firstInitialStart||requestStarted>=settle)
            throw new IllegalArgumentException("initial read must share its first absolute deadline");
        return new ObservationStabilityGate(requestStarted,end,settle);
    }
    private ObservationStabilityGate(long started,long deadline,long samplingDeadline){
        this.started=started;this.lastClock=started;this.requestDeadline=deadline;this.settleDeadline=samplingDeadline;
    }
    long settleDeadlineElapsed(){return settleDeadline;}

    /** Existing active-window identity/digest plus its observation truncation state. */
    public static final class FrameKey {
        public final String packageName,observedDigest;
        public final int windowId,rotation,left,top,right,bottom;
        public final boolean truncated;
        public FrameKey(String packageName,int windowId,int rotation,int left,int top,int right,int bottom,
                        String observedDigest,boolean truncated){
            if(packageName==null||packageName.isEmpty()||observedDigest==null||observedDigest.isEmpty())
                throw new IllegalArgumentException("observed window and digest required");
            this.packageName=packageName;this.windowId=windowId;this.rotation=rotation;
            this.left=left;this.top=top;this.right=right;this.bottom=bottom;
            this.observedDigest=observedDigest;this.truncated=truncated;
        }
        @Override public boolean equals(Object other){
            if(!(other instanceof FrameKey))return false;
            FrameKey value=(FrameKey)other;
            return windowId==value.windowId&&rotation==value.rotation&&left==value.left&&top==value.top
                    &&right==value.right&&bottom==value.bottom&&truncated==value.truncated
                    &&packageName.equals(value.packageName)&&observedDigest.equals(value.observedDigest);
        }
        @Override public int hashCode(){
            return Objects.hash(packageName,Integer.valueOf(windowId),Integer.valueOf(rotation),Integer.valueOf(left),
                    Integer.valueOf(top),Integer.valueOf(right),Integer.valueOf(bottom),observedDigest,Boolean.valueOf(truncated));
        }
    }

    private final long started,requestDeadline,settleDeadline;
    private long lastClock,previousAt;
    private FrameKey previous;
    private boolean retired;

    /** Main-admitted identity of one already-started same-frame read; no image or effect authority. */
    static final class InFlightRead {
        private final ObservationStabilityGate owner;
        private final FrameKey previous;
        private final long previousAt,admittedAt;
        private boolean consumed;
        private InFlightRead(ObservationStabilityGate owner,FrameKey previous,long previousAt,long admittedAt){
            this.owner=owner;this.previous=previous;this.previousAt=previousAt;this.admittedAt=admittedAt;
        }
    }
    private InFlightRead inFlightRead;
    private void invalidateInFlightRead(){
        if(inFlightRead!=null)inFlightRead.consumed=true;
        inFlightRead=null;
    }
    /** Only an existing complete key may bind a read before the original settle cutoff. */
    synchronized InFlightRead beginInFlightRead(long now,FrameKey expectedPrevious){
        if(inFlightRead!=null||!requestAlive(now,true)||now>=settleDeadline
                ||expectedPrevious==null||expectedPrevious.truncated||previous==null||previous.truncated
                ||!previous.equals(expectedPrevious)||now<previousAt||now-previousAt<SAMPLE_GAP_MS)return null;
        inFlightRead=new InFlightRead(this,previous,previousAt,now);return inFlightRead;
    }
    /** Finish that one real read inside the unchanged caller deadline; never admit a late new sample. */
    synchronized Result completeInFlightRead(InFlightRead read,long now,long readStarted,long readCompleted,
                                             FrameKey actual,boolean allowed){
        boolean current=read!=null&&read.owner==this&&inFlightRead==read&&!read.consumed;
        if(read!=null&&read.owner==this)read.consumed=true;
        if(inFlightRead==read)inFlightRead=null;
        if(retired||!allowed)return Result.CANCELLED;
        if(!requestAlive(now,true))return Result.EXPIRED;
        if(!current||now<settleDeadline||readStarted<read.admittedAt||readStarted>=settleDeadline
                ||readCompleted<readStarted||readCompleted>now||previous==null||actual==null||actual.truncated
                ||previousAt!=read.previousAt||!previous.equals(read.previous)||!read.previous.equals(actual)
                ||now<previousAt||now-previousAt<SAMPLE_GAP_MS)return Result.EXPIRED;
        return Result.READY;
    }


    public ObservationStabilityGate(long started,long requestDeadline){
        if(started<0||requestDeadline<0)throw new IllegalArgumentException("elapsed deadlines required");
        this.started=started;this.lastClock=started;this.requestDeadline=requestDeadline;
        long end=started>Long.MAX_VALUE-SETTLE_LIMIT_MS?Long.MAX_VALUE:started+SETTLE_LIMIT_MS;
        this.settleDeadline=Math.min(end,requestDeadline);
    }
    /** A screenshot may finish after the settle phase, but never after the caller's deadline. */
    public synchronized boolean requestAlive(long now,boolean allowed){
        if(retired||!allowed||now<started||now<lastClock||now>=requestDeadline)return false;
        lastClock=now;return true;
    }
    /** Null means no active root this time. It is not an empty, stable observation. */
    public synchronized Result sample(long now,FrameKey frame,boolean allowed){
        invalidateInFlightRead();
        if(retired||!allowed)return Result.CANCELLED;
        if(!requestAlive(now,true)||now>=settleDeadline)return Result.EXPIRED;
        if(frame==null){previous=null;previousAt=0;return Result.WAIT;}
        if(previous!=null&&previous.equals(frame)){
            return now-previousAt>=SAMPLE_GAP_MS?Result.READY:Result.WAIT;
        }
        previous=frame;previousAt=now;return Result.WAIT;
    }
    /** Explicit classified pair over two REAL keys. The caller must have compared complete values.
     * This timing helper grants no action or graph authority and never substitutes a digest. */
    synchronized Result sampleClassifiedPair(long now,FrameKey expectedPrevious,long expectedAt,FrameKey actual,boolean allowed){
        invalidateInFlightRead();
        if(retired||!allowed)return Result.CANCELLED;
        if(!requestAlive(now,true)||now>=settleDeadline)return Result.EXPIRED;
        boolean sameWindow=expectedPrevious!=null&&actual!=null&&!expectedPrevious.truncated&&!actual.truncated
                &&expectedPrevious.packageName.equals(actual.packageName)&&expectedPrevious.windowId==actual.windowId
                &&expectedPrevious.rotation==actual.rotation&&expectedPrevious.left==actual.left&&expectedPrevious.top==actual.top
                &&expectedPrevious.right==actual.right&&expectedPrevious.bottom==actual.bottom;
        if(sameWindow&&previous!=null&&previous.equals(expectedPrevious)&&previousAt==expectedAt
                &&now>=expectedAt&&now-expectedAt>=SAMPLE_GAP_MS){
            previous=actual;previousAt=now;return Result.READY;
        }
        return Result.WAIT;
    }
    /** Drop evidence after a changed screenshot; the original deadlines do not move. */
    public synchronized void resetEvidence(){invalidateInFlightRead();previous=null;previousAt=0;}
    public long nextSampleDelay(long now){return Math.max(0,Math.min(SAMPLE_GAP_MS,settleDeadline-now));}
    public synchronized void retire(){invalidateInFlightRead();retired=true;previous=null;}
}
