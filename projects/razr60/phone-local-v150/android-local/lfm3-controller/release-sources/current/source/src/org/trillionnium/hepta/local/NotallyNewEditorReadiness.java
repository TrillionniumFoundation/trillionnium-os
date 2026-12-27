package org.trillionnium.hepta.local;

/** Read-only stability admission for one original Notally editor capture.
 * Inputs are hashes of complete, independently owned observations. This object
 * supplies no node, action, task ownership or deadline extension. */
final class NotallyNewEditorReadiness {
    private final long originalDeadline;
    private final Thread thread=Thread.currentThread();
    private boolean bound,returned;
    private int display,window,task,parent;
    private String token,previousId,previousGraph,previousWindowSet;
    private long lastCompleted=-1;

    NotallyNewEditorReadiness(long originalDeadline){
        need(originalDeadline>0,"DEADLINE");this.originalDeadline=originalDeadline;
    }

    boolean observe(String observationId,String graph,String windowSet,int display,int window,int task,
            String token,int parent,long completed,long now){
        current();
        need(hex(observationId,32)&&hex(graph,64)&&hex(windowSet,64),"IDENTIFIERS");
        need(display>1&&window>=0&&task>0&&parent>0&&token!=null&&!token.isEmpty(),"OWNER_FIELDS");
        need(completed>=0&&now>=completed&&now<originalDeadline,"ORIGINAL_DEADLINE");
        need(lastCompleted<completed&&!observationId.equals(previousId),"NEW_COMPLETE_OBSERVATION");
        if(!bound){
            this.display=display;this.window=window;this.task=task;this.parent=parent;this.token=token;bound=true;
        }else need(this.display==display&&this.window==window&&this.task==task&&this.parent==parent
                &&this.token.equals(token),"OWNER_CHANGED");
        boolean stable=graph.equals(previousGraph)&&windowSet.equals(previousWindowSet);
        previousId=observationId;previousGraph=graph;previousWindowSet=windowSet;lastCompleted=completed;
        if(stable)returned=true;
        return stable;
    }

    /** A failed intervening complete read cannot count toward a stable pair. */
    void readFailed(){current();previousGraph=null;previousWindowSet=null;}

    private void current(){need(Thread.currentThread()==thread&&!returned,"CUSTODY_OR_REUSE");}
    private static boolean hex(String value,int length){
        if(value==null||value.length()!=length)return false;
        for(int i=0;i<value.length();i++){char c=value.charAt(i);if(!((c>='0'&&c<='9')||(c>='a'&&c<='f')))return false;}
        return true;
    }
    private static void need(boolean value,String code){
        if(!value)throw new IllegalStateException("GENERAL_APP_NOTALLY_NEW_EDITOR_"+code);
    }
}
