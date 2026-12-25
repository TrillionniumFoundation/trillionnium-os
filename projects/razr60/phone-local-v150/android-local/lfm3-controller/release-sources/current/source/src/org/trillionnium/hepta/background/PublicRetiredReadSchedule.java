package org.trillionnium.hepta.background;

/** The fixed read-only middle of a retired-foreign bracket. An optional before
 * text comes only from the current, single-claimed PublicTaskRead prefix. This
 * scheduler never supplies a deadline, parses identity, or grants authority. */
final class PublicRetiredReadSchedule {
    enum Part { RECENTS, ACTIVITIES, WINDOW_DISPLAYS, WINDOW_DETAILS }
    interface Source {
        void requireCurrent()throws Exception;
        String read(Part part)throws Exception;
    }
    static final class Texts {
        final String recentsBefore,activities,windowDisplays,windowDetails,recentsAfter;
        private Texts(String before,String activities,String displays,String windows,String after){
            recentsBefore=before;this.activities=activities;windowDisplays=displays;
            windowDetails=windows;recentsAfter=after;
        }
    }
    static Texts capture(Source source,String currentRecentsBefore)throws Exception{
        if(source==null)throw new IllegalArgumentException("RETIRED_READ_SCHEDULE_SOURCE");
        source.requireCurrent();
        final String before,activities,displays,windows;
        if(currentRecentsBefore==null){
            // Original callers retain their original complete read order.
            before=read(source,Part.RECENTS);
            activities=read(source,Part.ACTIVITIES);
            displays=read(source,Part.WINDOW_DISPLAYS);
            windows=read(source,Part.WINDOW_DETAILS);
        }else{
            if(currentRecentsBefore.isEmpty())throw new IllegalArgumentException("RETIRED_READ_SCHEDULE_EMPTY_PREFIX");
            before=currentRecentsBefore;
            displays=read(source,Part.WINDOW_DISPLAYS);
            windows=read(source,Part.WINDOW_DETAILS);
            // The original dormant activities were read before the WM sample.
            // This second real activities sample is after WM, so the complete
            // activity comparison still brackets all window reads.
            activities=read(source,Part.ACTIVITIES);
        }
        String after=read(source,Part.RECENTS);
        source.requireCurrent();
        return new Texts(before,activities,displays,windows,after);
    }
    private static String read(Source source,Part part)throws Exception{
        source.requireCurrent();String text=source.read(part);source.requireCurrent();
        if(text==null)throw new IllegalArgumentException("RETIRED_READ_SCHEDULE_NULL_TEXT");
        return text;
    }
    private PublicRetiredReadSchedule(){}
}
