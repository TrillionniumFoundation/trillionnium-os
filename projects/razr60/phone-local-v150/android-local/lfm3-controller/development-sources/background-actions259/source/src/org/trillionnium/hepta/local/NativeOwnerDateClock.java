package org.trillionnium.hepta.local;

/** The only platform reader for natural OWNER date normalization. No host clock,
 * page text, model response, profile mutation, or input enters this capture. */
final class NativeOwnerDateClock {
    private NativeOwnerDateClock(){}
    static NativeAppGoal.DeviceDateBasis forOwner(String owner){
        return NativeAppGoal.needsDeviceDateBasis(owner)?capture():null;
    }
    static NativeAppGoal.DeviceDateBasis capture(){
        long started=android.os.SystemClock.elapsedRealtime();
        String firstZone=java.time.ZoneId.systemDefault().getId();
        long wall=System.currentTimeMillis();
        String lastZone=java.time.ZoneId.systemDefault().getId();
        long confirmedWall=System.currentTimeMillis();
        long finished=android.os.SystemClock.elapsedRealtime();
        return NativeAppGoal.DeviceDateBasis.fromDeviceSamples(wall,confirmedWall,started,finished,firstZone,lastZone);
    }
    static void requireCurrent(NativeAppGoal goal){
        if(goal!=null&&goal.deviceDateBasis!=null)goal.requireDeviceDateCurrent(capture());
    }
}
