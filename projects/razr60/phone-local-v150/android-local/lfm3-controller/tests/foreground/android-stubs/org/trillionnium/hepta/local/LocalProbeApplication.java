package org.trillionnium.hepta.local;
public final class LocalProbeApplication extends android.app.Application {
    final LocalTaskSession tasks=new LocalTaskSession();
    public LocalTaskSession taskSession(){return tasks;}
}
