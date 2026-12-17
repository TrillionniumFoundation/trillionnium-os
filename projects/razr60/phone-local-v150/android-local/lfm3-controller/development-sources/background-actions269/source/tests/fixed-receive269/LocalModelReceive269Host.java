package org.trillionnium.hepta.local;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Actual complete production classes; Android Binder/Context/file IO are not invoked. */
public final class LocalModelReceive269Host {
    interface Work {void run() throws Exception;}
    static int assertions;
    static final JSONArray cases=new JSONArray();
    static void check(boolean value,String reason){assertions++;if(!value)throw new AssertionError(reason);}
    static void rejects(Work work,String reason)throws Exception{
        assertions++;
        try{work.run();}catch(IllegalArgumentException|IllegalStateException|SecurityException|java.io.IOException expected){return;}
        throw new AssertionError("accepted "+reason);
    }
    static Object invoke(String name,Class<?> type,Object value)throws Exception{
        Method method=LocalModelReceiveProvider.class.getDeclaredMethod(name,type);method.setAccessible(true);
        try{return method.invoke(null,value);}
        catch(InvocationTargetException failure){
            Throwable cause=failure.getCause();if(cause instanceof Exception)throw (Exception)cause;
            if(cause instanceof Error)throw (Error)cause;throw failure;
        }
    }
    static String sha(byte[] bytes)throws Exception{
        StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))
            hex.append(String.format("%02x",b&255));return hex.toString();
    }
    static String origin(Class<?> type)throws Exception{
        return Paths.get(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().toString();
    }
    static void caseName(String name){cases.put(name);}
    static String[][] routes={
        {"begin_lfm3_v1","lfm3",ModelProfile.LFM3.id+"/model"},
        {"begin_lfm25_v1","lfm25",ModelProfile.LFM25_8B_A1B.id+"/model"},
        {"begin_sico2b_model_v1","sico2b-model",ModelProfile.SICO_GUI_2B.id+"/model"},
        {"begin_sico2b_projector_v1","sico2b-projector",ModelProfile.SICO_GUI_2B.id+"/projector"}};

    public static void main(String[] args)throws Exception{
        check(args.length==2,"candidate classes and final268 JAR are required");
        String candidate=Paths.get(args[0]).toRealPath().toString(),baseline=Paths.get(args[1]).toRealPath().toString();
        JSONObject origins=new JSONObject();
        for(Class<?> type:new Class<?>[]{LocalModelReceiveProvider.class,LocalModelReceiveFile.class,LocalModelStagedSource.class}){
            String actual=origin(type);check(candidate.equals(actual),"changed complete class origin "+type.getName());origins.put(type.getName(),actual);
        }
        for(Class<?> type:new Class<?>[]{LocalModelImportAsset.class,LocalModelImportFile.class,ModelReceiveState.class,
                ModelImportStream.class,ModelProfile.class,VlmResultContract.class,LocalRuntimeConfig.class}){
            String actual=origin(type);check(baseline.equals(actual),"unchanged actual product origin "+type.getName());origins.put(type.getName(),actual);
        }
        caseName("actual_complete_candidate_and_final268_dependency_class_origins");

        LinkedHashSet<String> assetIds=new LinkedHashSet<>();
        for(String[] row:routes){
            LocalModelImportAsset asset=LocalModelImportAsset.named(row[2]);assetIds.add(row[2]);
            check(invoke("beginAsset",String.class,row[0])==asset,"fixed begin selects exact singleton");
            check(invoke("fixedAsset",String.class,row[1])==asset,"canonical URI route selects same singleton");
            check(row[1].equals(invoke("route",LocalModelImportAsset.class,asset)),"route roundtrip");
            check(LocalModelReceiveFile.fixedAsset(row[2])==asset,"receive file fixed singleton");
            check(LocalModelStagedSource.named(row[2])==asset,"ordinary staged importer uses same singleton");
            LocalModelReceiveFile.pins(asset);
        }
        check(LocalModelStagedSource.assets().size()==4,"exact four staged files");
        LinkedHashSet<String> actualIds=new LinkedHashSet<>();for(LocalModelImportAsset asset:LocalModelStagedSource.assets())actualIds.add(asset.id);
        check(assetIds.equals(actualIds),"no other staged assets admitted");
        caseName("closed_four_method_route_asset_mapping_preserves_legacy_lfm");

        for(String method:new String[]{null,"","begin_sico2b_v1","begin_sico2b_model_v2","BEGIN_SICO2B_MODEL_V1",
                "begin_sico2b_model_v1 ","status_v1","cancel_v1","begin_lfm3_v1/../../model"})
            check(invoke("beginAsset",String.class,method)==null,"unsupported method never begins a receive");
        for(String route:new String[]{null,"","sico2b","SICO2B-MODEL","sico2b-model/../projector",
                "sico2b-model?path=/data","sico2b-model%2fprojector","sico2b-projector/",ModelProfile.SICO_GUI_2B.id+"/model"})
            rejects(()->invoke("fixedAsset",String.class,route),"noncanonical route "+route);
        caseName("method_and_route_aliases_paths_and_unknown_versions_refuse");

        LocalModelImportAsset model=LocalModelReceiveFile.fixedAsset(ModelProfile.SICO_GUI_2B.id+"/model");
        LocalModelImportAsset projector=LocalModelReceiveFile.fixedAsset(ModelProfile.SICO_GUI_2B.id+"/projector");
        check(model!=projector&&!model.bundle&&!projector.bundle,"separate nonbundle assets");
        check(model.pin.bytes==1286904448L&&projector.pin.bytes==668227200L,"independent exact lengths");
        check(model.pin.sha256.equals("17c2f3b6e21f91e6ed774569f4fafff2da89bd42ac83e405afb3d276b04cd5cc"),"exact model digest");
        check(projector.pin.sha256.equals("6bc03bb44991d30fb20021092429b05c2043974b4effd5c4071d7f9d5cb224f0"),"exact projector digest");
        check(model.pin.filename.equals("Sico-GUI-2B.Q4_K_M.gguf")&&projector.pin.filename.equals("Sico-GUI-2B.mmproj-f16.gguf"),"independent exact names");
        check(model.pin.directory.equals("sico-gui-2b-model")&&projector.pin.directory.equals("sico-gui-2b-model"),"closed private destination");
        check(!model.pin.sha256.equals(projector.pin.sha256),"model/projector cannot substitute");
        caseName("fixed_2b_model_and_projector_pins_match_qualified_download");

        for(String id:new String[]{null,"",ModelProfile.SICO_GUI_4B.id+"/model",ModelProfile.LFM3_VL_2B.id+"/projector",
                LocalModelImportAsset.MOBI047_BUNDLE,ModelProfile.SICO_GUI_2B.id+"/model/..",ModelProfile.SICO_GUI_2B.id+"/MODEL"}){
            rejects(()->LocalModelReceiveFile.fixedAsset(id),"foreign or mutable receiver asset");
            rejects(()->LocalModelStagedSource.named(id),"foreign staged source");
        }
        rejects(()->LocalModelReceiveFile.pins(null),"null asset");
        Constructor<LocalModelImportAsset> constructor=LocalModelImportAsset.class.getDeclaredConstructor(ModelProfile.class,boolean.class);
        constructor.setAccessible(true);LocalModelImportAsset cloned=constructor.newInstance(ModelProfile.SICO_GUI_2B,false);
        check(cloned.id.equals(model.id)&&cloned.pin.sha256.equals(model.pin.sha256),"counterexample clone has matching value pins");
        rejects(()->LocalModelReceiveFile.pins(cloned),"non-authoritative asset clone");
        rejects(()->invoke("route",LocalModelImportAsset.class,cloned),"URI route from non-authoritative clone");
        caseName("foreign_profiles_bundles_paths_and_value_equal_clones_refuse");

        check(ModelProfile.SICO_GUI_2B.minimumAvailableBytes==4831838208L,"2B engineering prior unchanged");
        check(ModelProfile.SICO_GUI_4B.minimumAvailableBytes==6442450944L,"4B six GiB gate unchanged");
        check(VlmResultContract.SICO_GUI_2B.modelSha256.equals(model.pin.sha256)
                &&VlmResultContract.SICO_GUI_2B.projectorSha256.equals(projector.pin.sha256),"native/Java contract agrees");
        caseName("memory_floors_and_existing_native_contract_unchanged");

        String token="0123456789abcdef0123456789abcdef";
        for(String bad:new String[]{null,"",token.substring(1),token+"0",token.toUpperCase(),"g"+token.substring(1),token+"\n"})
            rejects(()->ModelReceiveState.requireToken(bad),"bad receiver nonce");
        ModelReceiveState owner=new ModelReceiveState(token,2000,1000);
        owner.requireOwner(token,2000);check(owner.deadline()==121000L,"original open window");
        rejects(()->owner.requireOwner("1123456789abcdef0123456789abcdef",2000),"changed nonce");
        rejects(()->owner.requireOwner(token,10481),"changed caller UID");
        caseName("actual_unchanged_nonce_owner_and_open_window_gates");

        owner.open(1100);check(owner.opened()&&owner.workerRunning()&&owner.deadline()==601100L,"single stream with original transfer window");
        rejects(()->owner.open(1200),"second write stream");owner.check(601099);
        rejects(()->owner.check(601100),"original transfer expiry");
        check(owner.cancel(),"cancel owns current stream");rejects(()->owner.check(1300),"cancelled transfer");
        check(!owner.startCleanup(),"live worker cannot be bypassed by second cleanup");
        owner.finish(false,true,"cancelled");check(owner.terminal()&&!owner.ready(),"cancel cleanup distinct from readiness");
        caseName("actual_single_stream_deadline_cancellation_and_cleanup_state");

        ModelReceiveState ready=new ModelReceiveState(token,2000,2000);ready.open(2100);
        rejects(()->ready.finish(true,true,""),"ready before actual commit");
        ready.verifying();ready.committed();check(!ready.cancel(),"commit not interrupted by second cancellation");
        ready.finish(true,true,"");check(ready.ready()&&ready.terminal(),"ready requires original committed and cleanup-known state");
        rejects(()->ready.open(2200),"ready cannot reopen");
        ModelReceiveState expired=new ModelReceiveState(token,2000,0);
        check(expired.expire(120000L),"original unopened deadline expiry");
        rejects(()->expired.open(120000L),"expired receive not reopened");
        caseName("actual_commit_ready_and_expired_session_do_not_reopen");

        byte[] bytes="verified-fixture-2b\n".getBytes("UTF-8");String digest=sha(bytes);
        ByteArrayOutputStream copied=new ByteArrayOutputStream();
        ModelImportStream.copy(new ByteArrayInputStream(bytes),copied,bytes.length,digest,()->false,null);
        check(Arrays.equals(bytes,copied.toByteArray()),"actual full stream copies exact complete bytes");
        rejects(()->ModelImportStream.copy(new ByteArrayInputStream(bytes),new ByteArrayOutputStream(),bytes.length,
                "0000000000000000000000000000000000000000000000000000000000000000",()->false,null),"wrong full digest");
        rejects(()->ModelImportStream.copy(new ByteArrayInputStream(bytes),new ByteArrayOutputStream(),bytes.length+1,digest,()->false,null),"truncated stream");
        rejects(()->ModelImportStream.copy(new ByteArrayInputStream(bytes),new ByteArrayOutputStream(),bytes.length-1,digest,()->false,null),"extra stream bytes");
        ByteArrayOutputStream cancelled=new ByteArrayOutputStream();
        rejects(()->ModelImportStream.copy(new ByteArrayInputStream(bytes),cancelled,bytes.length,digest,()->true,null),"cancelled stream");
        check(cancelled.size()==0,"cancellation before first read writes no bytes");
        caseName("actual_unchanged_stream_size_complete_sha_and_cancellation_gates");

        JSONObject result=new JSONObject().put("schema","hepta.sico2b-fixed-receive.host.v1").put("passed",true)
                .put("cases",cases.length()).put("assertions",assertions).put("case_names",cases)
                .put("class_origins",origins).put("complete_changed_production_classes_loaded",true)
                .put("unchanged_production_state_and_stream_classes_loaded",true)
                .put("phone_operations",0).put("android_binder_or_content_provider_instance_executed",false)
                .put("android_context_or_filesystem_executed",false).put("actual_model_files_transferred",false)
                .put("runtime_configuration_changed",false).put("private_model_import_performed",false);
        System.out.println(result.toString());
    }
}
