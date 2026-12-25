package org.trillionnium.hepta.background;

import java.util.List;
import java.util.Set;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Platform;
import org.trillionnium.hepta.background.BackgroundOwnedSingleTask.Task;

/** Delegates the existing real organizer, changing only launch-options binding.
 * A standard WebHelper leaf uses launchRoot+cookie; launchTaskId/inTask is never set. */
final class WebHelperTaskOrganizer implements Platform {
    private final BackgroundTaskOrganizer actual;
    WebHelperTaskOrganizer(BackgroundTaskOrganizer actual){
        if(actual==null)throw new IllegalArgumentException("actual organizer required");
        this.actual=actual;
    }
    public Object newCookie(){return actual.newCookie();}
    public void guard()throws Exception{actual.guard();}
    public List<Task> roots()throws Exception{return actual.roots();}
    public List<Task> children(Object token)throws Exception{return actual.children(token);}
    public Set<Integer> liveTaskIds()throws Exception{return actual.liveTaskIds();}
    public Set<Integer> liveLeafTaskIds()throws Exception{return actual.liveLeafTaskIds();}
    public String activitiesDump()throws Exception{return actual.activitiesDump();}
    public String recentsDump()throws Exception{return actual.recentsDump();}
    public void createRoot(Object cookie)throws Exception{actual.createRoot(cookie);}
    public void reparentEmpty(Object child,Object parent)throws Exception{actual.reparentEmpty(child,parent);}
    public void bindLaunch(Object root,int rootId,Object cookie)throws Exception{actual.bindProfileRoot(root,cookie);}
    public void removeOwnedLeaf(Object token)throws Exception{actual.removeOwnedLeaf(token);}
    public boolean deleteOwnedContainer(Object token)throws Exception{return actual.deleteOwnedContainer(token);}
}
