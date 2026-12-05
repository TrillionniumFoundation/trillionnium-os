package org.trillionnium.hepta.local;

import java.util.concurrent.TimeUnit;

/** Controls only the Process object returned to this caller; never signals a numeric PID/group. */
final class Mobi048DirectProcessReaper {
    static final class Result {
        boolean exitObserved,terminationSent,forceSent;Integer exitCode;
    }
    static Result terminateAndObserve(Process process,long softMillis,long forceMillis)throws InterruptedException{
        if(process==null||softMillis<0||forceMillis<0||softMillis+forceMillis>12000)
            throw new IllegalArgumentException("owned Process and bounded wait required");
        Result r=new Result();
        if(process.isAlive()){
            process.destroy();r.terminationSent=true;
            if(!process.waitFor(softMillis,TimeUnit.MILLISECONDS)){
                process.destroyForcibly();r.forceSent=true;
                process.waitFor(forceMillis,TimeUnit.MILLISECONDS);
            }
        }
        if(!process.isAlive()){r.exitObserved=true;r.exitCode=process.exitValue();}
        return r;
    }
    private Mobi048DirectProcessReaper(){}
}
