package org.trillionnium.hepta.local;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.Display;

/** A separate standard Activity and affinity; it never reuses the personal MainActivity task. */
public final class BackgroundControlActivity extends MainActivity {
    private static final String SAVED="hepta_background_control_instance";
    private BackgroundControlEntry entry;

    private BackgroundControlEntry observe() throws Exception {
        Display display=getDisplay();Intent intent=getIntent();
        if(display==null||intent==null||getComponentName()==null)
            throw new IllegalArgumentException("CONTROL_ENTRY_UNAVAILABLE");
        ActivityInfo activity=getPackageManager().getActivityInfo(getComponentName(),0);
        if(activity==null||activity.applicationInfo==null||activity.targetActivity!=null
                ||!BackgroundControlEntry.PACKAGE.equals(activity.packageName)
                ||!getClass().getName().equals(activity.name)
                ||!Intent.ACTION_MAIN.equals(intent.getAction())
                ||!intent.hasCategory(Intent.CATEGORY_LAUNCHER))
            throw new IllegalArgumentException("CONTROL_MANIFEST_OR_INTENT");
        BackgroundControlEntry current=BackgroundControlEntry.bind(android.os.Process.myUid(),activity.applicationInfo.uid,
                getTaskId(),display.getDisplayId(),display.getFlags(),display.getName(),display.isValid(),isTaskRoot(),
                getComponentName().flattenToString(),activity.launchMode,activity.taskAffinity,intent.getFlags(),
                intent.getIntExtra(BackgroundControlEntry.DISPLAY_EXTRA,-1),
                intent.getStringExtra(BackgroundControlEntry.UNIQUE_EXTRA),
                intent.getStringExtra(BackgroundControlEntry.NAME_EXTRA),
                intent.getStringExtra(BackgroundControlEntry.GENERATION_EXTRA));
        return current;
    }
    @Override protected void validateControllerEntry(Bundle state) throws Exception {
        BackgroundControlEntry current=observe();
        if(state!=null&&!current.savedIdentity().equals(state.getString(SAVED)))
            throw new IllegalArgumentException("CONTROL_RECREATED_IDENTITY_CHANGED");
        entry=current;
    }
    @Override protected boolean controllerEntryCurrent() {
        try{if(entry==null)return false;entry.requireSame(observe());return true;}
        catch(Exception unavailable){return false;}
    }
    org.trillionnium.hepta.background.PublicPermissionControllerUi.Locator permissionControllerLocator(String ownerSha256)throws Exception{
        if(entry==null||android.os.Looper.myLooper()!=android.os.Looper.getMainLooper())
            throw new IllegalStateException("CONTROLLER_UI_MAIN_THREAD_REQUIRED");
        BackgroundControlEntry current=observe();entry.requireSame(current);
        return org.trillionnium.hepta.background.PublicPermissionControllerUi.fromBackgroundControlButton(
                android.os.Process.myUid(),android.os.Process.myPid(),current.task,current.display,
                android.os.SystemClock.elapsedRealtime(),ownerSha256,current.hostUnique,current.name,current.generation);
    }
    /** Evidence-only copy after the original observation/identity validation.
     * hostUnique remains a host reference, not an SDK-observed unique ID. */
    BackgroundControlEntry startAttemptEntry()throws Exception{
        if(entry==null||android.os.Looper.myLooper()!=android.os.Looper.getMainLooper())
            throw new IllegalStateException("CONTROLLER_UI_MAIN_THREAD_REQUIRED");
        BackgroundControlEntry current=observe();entry.requireSame(current);return current;
    }
    @Override protected boolean recoveryOnlyEntryAllowed(){return true;}
    @Override protected boolean acceptControllerIntent(Intent intent){return false;}
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);if(entry!=null)state.putString(SAVED,entry.savedIdentity());
    }
}
