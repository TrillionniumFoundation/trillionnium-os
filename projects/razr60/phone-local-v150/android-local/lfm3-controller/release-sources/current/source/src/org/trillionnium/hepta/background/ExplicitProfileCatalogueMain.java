package org.trillionnium.hepta.background;

import android.content.Context;
import android.os.Looper;
import android.os.SystemClock;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import org.json.JSONArray;
import org.json.JSONObject;

/** Read-only catalogue and chosen-installation resolution; no display/task/input API. */
public final class ExplicitProfileCatalogueMain {
    public static final String SCHEMA="hepta.explicit-profile-catalogue.v2";
    public static final String PROFILE_NOT_READY="EXPLICIT_CATALOGUE_PROFILE_NOT_READY";
    private static final long LIMIT_MS=7000;
    private ExplicitProfileCatalogueMain(){}
    public static void main(String[] args){
        final long deadline=SystemClock.elapsedRealtime()+LIMIT_MS;final AtomicBoolean emitted=new AtomicBoolean();
        int owner=-1,exit=70;String request=null;
        try{
            if((args.length!=4&&args.length!=6)||!"--owner-uid".equals(args[0])||!"--request-id".equals(args[2])
                    ||!args[1].matches("[1-9][0-9]{4}")||!ProfileIdentity.uuid(args[3])
                    ||args.length==6&&!"--choice-v2".equals(args[4]))throw new IOException("EXPLICIT_CATALOGUE_ARGUMENTS");
            owner=Integer.parseInt(args[1]);request=args[3];
            if(owner<10000||owner>=90000||android.os.Process.myUid()!=0)throw new IOException("EXPLICIT_CATALOGUE_ROOT_OWNER");
            System.err.println("HEPTA_CATALOGUE_MAIN_V1 "+owner+" "+request+" "+android.os.Process.myPid()+" "+(deadline-LIMIT_MS)+" "+deadline);System.err.flush();
            final int boundOwner=owner;final String boundRequest=request;
            Thread watchdog=new Thread(()->{
                while(SystemClock.elapsedRealtime()<deadline){try{Thread.sleep(Math.max(1,Math.min(100,deadline-SystemClock.elapsedRealtime())));}catch(InterruptedException ignored){}}
                emit(emitted,boundOwner,boundRequest,new JSONArray(),null,null,"EXPLICIT_CATALOGUE_DEADLINE");Runtime.getRuntime().halt(70);
            },"HeptaExplicitCatalogueDeadline");watchdog.setDaemon(true);watchdog.start();
            if(Looper.getMainLooper()==null)Looper.prepareMainLooper();
            Object thread=Class.forName("android.app.ActivityThread").getMethod("systemMain").invoke(null);
            Context system=(Context)thread.getClass().getMethod("getSystemContext").invoke(thread);
            Context shell=system.createPackageContext("com.android.shell",0);
            String[] owners=shell.getPackageManager().getPackagesForUid(owner);
            if(owners==null||!Arrays.asList(owners).contains("org.trillionnium.hepta.local"))throw new IOException("EXPLICIT_CATALOGUE_OWNER_MISMATCH");
            ProfilePackages packages=new ProfilePackages(shell);JSONArray choices=new JSONArray();
            ExplicitProfileChoice choice=null;ExplicitProfileTarget target=null;
            if(args.length==4){
                java.util.List<ExplicitProfileChoice> first=packages.explicitChoices(deadline),last=packages.explicitChoices(deadline);
                if(first.size()!=last.size())throw new IOException("EXPLICIT_CATALOGUE_CHANGED");
                for(int n=0;n<first.size();n++){
                    if(!first.get(n).wire().equals(last.get(n).wire()))throw new IOException("EXPLICIT_CATALOGUE_CHANGED");
                    choices.put(first.get(n).wire());
                }
            }else{
                choice=ExplicitProfileChoice.fromWire(args[5]);
                ProfilePackages.Readback actual=packages.resolveExplicit(choice,deadline);
                if(!(actual.target instanceof ExplicitProfileTarget))throw new IOException("EXPLICIT_CATALOGUE_TARGET_DOMAIN");
                target=(ExplicitProfileTarget)actual.target;
            }
            if(SystemClock.elapsedRealtime()>=deadline)throw new IOException("EXPLICIT_CATALOGUE_DEADLINE");
            emit(emitted,owner,request,choices,choice,target,null);exit=0;
        }catch(Throwable error){emit(emitted,owner,request,new JSONArray(),null,null,failureCode(error));}
        System.exit(exit);
    }
    /** Failure diagnosis only. This never returns a choice or changes profile state. */
    static String failureCode(Throwable error){
        return error instanceof IOException&&"PROFILE_NOT_RUNNING_UNLOCKED".equals(error.getMessage())
                ?PROFILE_NOT_READY:"EXPLICIT_CATALOGUE_UNAVAILABLE";
    }
    private static void emit(AtomicBoolean emitted,int owner,String request,JSONArray choices,
            ExplicitProfileChoice choice,ExplicitProfileTarget target,String error){
        if(!emitted.compareAndSet(false,true))return;
        try{JSONObject out=new JSONObject().put("schema",SCHEMA).put("owner_uid",owner)
                .put("request_id",request==null?JSONObject.NULL:request).put("choices",choices)
                .put("choice_wire",choice==null?JSONObject.NULL:choice.wire())
                .put("target_wire",target==null?JSONObject.NULL:target.wire())
                .put("capability",ExplicitProfileTarget.CAPABILITY).put("grants_action_authority",false)
                .put("error",error==null?JSONObject.NULL:error);
            if(out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>65536)throw new IOException("EXPLICIT_CATALOGUE_OUTPUT_BOUND");
            System.out.println(out);System.out.flush();
        }catch(Throwable ignored){System.err.println("explicit_catalogue_output_failed");}
    }
}
