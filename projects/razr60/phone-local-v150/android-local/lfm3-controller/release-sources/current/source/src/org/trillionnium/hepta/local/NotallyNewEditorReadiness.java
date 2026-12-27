package org.trillionnium.hepta.local;

/** Read-only qualification before a new editor's first input child exists.
 * No action, retry grant, model call, Android input or serialized authority. */
final class NotallyNewEditorReadiness {
    static final int MAX_COMPLETE_READS=4;
    static final long MAX_READ_MS=16000;
    private NotallyNewEditorReadiness() {}

    interface Port<T extends AutoCloseable> {
        long now();
        void requireCurrent()throws Exception;
        T read(long originalDeadline)throws Exception;
        void requireCandidate(T value)throws Exception;
        boolean sameComplete(T before,T after)throws Exception;
    }

    static boolean newBlankEditor(int actions,boolean editor,boolean home,
            boolean created,boolean blankObserved,boolean titleAccepted,boolean bodyAccepted,
            boolean titleCommitted,boolean leftAccepted,boolean reopened,String title,String body){
        return actions==1&&editor&&!home&&created&&blankObserved&&!titleAccepted&&!bodyAccepted
                &&!titleCommitted&&!leftAccepted&&!reopened&&title!=null&&body!=null
                &&title.isEmpty()&&body.isEmpty();
    }

    /** Takes ownership of initial, including when qualification fails.
     * The first complete capture counts towards the four-read limit. Exceptions
     * propagate; only unequal, otherwise valid complete frames are discarded. */
    static <T extends AutoCloseable>T retain(Port<T> port,T initial,long began,long originalDeadline)throws Exception{
        T retained=initial;boolean returned=false;
        try{
            need(port!=null&&initial!=null&&began>=0&&originalDeadline>began
                    &&originalDeadline-began<=MAX_READ_MS,"ORIGINAL_READ_BUDGET");
            long previous=currentTime(port,began,originalDeadline);
            port.requireCandidate(retained);
            for(int completeReads=1;completeReads<MAX_COMPLETE_READS;completeReads++){
                previous=currentTime(port,previous,originalDeadline);
                T next=null;
                try{
                    next=port.read(originalDeadline);
                    need(next!=null,"COMPLETE_FRAME_REQUIRED");
                    if(next==retained){next=null;throw new IllegalStateException("NOTALLY_EDITOR_READINESS_FRAME_REUSED");}
                    previous=currentTime(port,previous,originalDeadline);
                    port.requireCandidate(next);
                    boolean stable=port.sameComplete(retained,next);
                    previous=currentTime(port,previous,originalDeadline);
                    T discarded=retained;retained=next;next=null;discarded.close();
                    previous=currentTime(port,previous,originalDeadline);
                    if(stable){returned=true;return retained;}
                }finally{if(next!=null)next.close();}
            }
            throw new IllegalStateException("NOTALLY_EDITOR_READINESS_COMPLETE_READ_LIMIT");
        }finally{if(!returned&&retained!=null)retained.close();}
    }
    private static long currentTime(Port<?> port,long previous,long deadline)throws Exception{
        port.requireCurrent();long now=port.now();
        need(now>=previous&&now<deadline,"ORIGINAL_CLOCK_OR_DEADLINE");return now;
    }
    private static void need(boolean value,String why){
        if(!value)throw new IllegalStateException("NOTALLY_EDITOR_READINESS_"+why);
    }
}
