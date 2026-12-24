package org.trillionnium.hepta.local;

import android.content.Context;

/** Successful-promotion legacy IO port. Not an Android Service, platform API or task dispatcher. */
final class LocalTaskForegroundService {
    private LocalTaskForegroundService(){throw new AssertionError("no service instance in legacy fixture");}
    static TaskForegroundOwner createOwner(Context context,TaskForegroundOwner.Cancellation cancellation){
        if(context==null)throw new AssertionError("fixture context required");
        return new TaskForegroundOwner(cancellation);
    }
}
