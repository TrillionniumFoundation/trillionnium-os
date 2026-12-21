package org.trillionnium.hepta.local;

import java.util.Map;

/** Pure receipt predicates; cleanup is about the directly attached Process, not model quality. */
final class Qwen4AppSessionContract {
    static final String SCHEMA="hepta.mobi048.qwen4.app-owned-session.v1";
    static boolean id(Object v){return v instanceof String&&((String)v).matches("[0-9a-f]{32}");}
    static boolean sha(Object v){return v instanceof String&&((String)v).matches("[0-9a-f]{64}");}
    static boolean integer(Object v){if(!(v instanceof Number))return false;double n=((Number)v).doubleValue();return !Double.isNaN(n)&&!Double.isInfinite(n)&&n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE&&Math.rint(n)==n;}
    static boolean cleanTerminal(Map<String,Object> m,int uid){
        if(m==null||!SCHEMA.equals(m.get("schema"))||!id(m.get("request_id"))||!integer(m.get("app_uid"))
                ||((Number)m.get("app_uid")).longValue()!=uid||!"terminal".equals(m.get("phase"))
                ||!Boolean.FALSE.equals(m.get("pending"))||!Boolean.FALSE.equals(m.get("running"))
                ||!Boolean.TRUE.equals(m.get("cleanup_known"))||!Boolean.TRUE.equals(m.get("model_sidecars_known_closed"))||!Boolean.FALSE.equals(m.get("automatic_resume"))
                ||!sha(m.get("app_receipt_sha256")))return false;
        boolean attempted=Boolean.TRUE.equals(m.get("launch_attempted")),started=Boolean.TRUE.equals(m.get("process_started"));
        if(!(m.get("launch_attempted") instanceof Boolean)||!(m.get("process_started") instanceof Boolean)
                ||!(m.get("process_exit_observed") instanceof Boolean))return false;
        if(!attempted)return !started&&!Boolean.TRUE.equals(m.get("process_exit_observed"))&&m.get("exit_code")==null;
        return started&&Boolean.TRUE.equals(m.get("process_exit_observed"))&&integer(m.get("exit_code"));
    }
    static boolean cleanupKnown(boolean launchAttempted,boolean processReturned,boolean exitObserved,boolean processAlive){
        return !launchAttempted?(!processReturned&&!exitObserved&&!processAlive):
            processReturned&&exitObserved&&!processAlive;
    }
    static boolean canRelease(boolean physicalCleanupKnown,boolean modelSidecarsClosed,boolean terminalPersisted,boolean recoveryBlocked){
        return physicalCleanupKnown&&modelSidecarsClosed&&terminalPersisted&&!recoveryBlocked;
    }
    private Qwen4AppSessionContract(){}
}
