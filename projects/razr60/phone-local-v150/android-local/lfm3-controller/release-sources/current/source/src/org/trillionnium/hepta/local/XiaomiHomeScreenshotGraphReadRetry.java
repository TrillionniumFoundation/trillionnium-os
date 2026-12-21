package org.trillionnium.hepta.local;

/** One full B reread under its original ordinary pixel request. The source
 * sampling pair remains historical; no missing node or census is accepted. */
final class XiaomiHomeScreenshotGraphReadRetry {
    static final long MAX_READ_MS=3000, REMAINING_C_AND_PUBLICATION_MS=4000;
    private boolean used;
    synchronized boolean used(){return used;}
    synchronized long claim(long started,long deadline,long now,boolean typedHintChild,String path){
        if(used||!typedHintChild||!("0/0/3/0".equals(path)||"0/0/3/0/0".equals(path))
                ||started<0||now<started||deadline<=now
                ||deadline-now<MAX_READ_MS+REMAINING_C_AND_PUBLICATION_MS)return -1;
        used=true;return now+MAX_READ_MS;
    }
}
