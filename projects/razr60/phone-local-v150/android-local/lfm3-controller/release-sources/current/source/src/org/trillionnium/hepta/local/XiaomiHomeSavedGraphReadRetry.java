package org.trillionnium.hepta.local;

/** One shorter read budget, owned by one original ordinary observation request.
 * This supplies no window/owner/completeness proof and no publication or action authority. */
final class XiaomiHomeSavedGraphReadRetry {
    static final long MAX_READ_MS=3000, PUBLICATION_RESERVE_MS=2000;
    private boolean used;
    synchronized boolean used(){return used;}
    synchronized long claim(long started,long deadline,long now,boolean typedHintChild,String path){
        if(used||!typedHintChild||!("0/0/3/0".equals(path)||"0/0/3/0/0".equals(path))
                ||started<0||now<started||deadline<=now
                ||deadline-now<MAX_READ_MS+PUBLICATION_RESERVE_MS)return -1;
        used=true;
        // Remaining-time check proves this cannot overflow or extend the original deadline.
        return now+MAX_READ_MS;
    }
}
