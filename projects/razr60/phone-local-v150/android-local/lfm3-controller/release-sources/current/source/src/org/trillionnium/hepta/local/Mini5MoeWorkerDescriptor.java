package org.trillionnium.hepta.local;

import java.io.File;

/** Closed MiniCPM pairing. Qwen4 remains exclusively on its original 0.5.4 adapter. */
enum Mini5MoeWorkerDescriptor {
    MINICPM5_MOE15B;
    final ModelProfile profile=ModelProfile.MINICPM5_MOE_15B_Q3_COMPACT;
    final String modelDirectory=Mini5MoePins.MODEL_DIRECTORY;
    final String modelSourceCommit=Mini5MoePins.MODEL_SOURCE_COMMIT;
    final String modelManifestSha256=Mini5MoePins.MODEL_MANIFEST_SHA256;
    final String worker=Mini5MoePins.WORKER,workerSha256=Mini5MoePins.WORKER_SHA256;
    final long workerBytes=Mini5MoePins.WORKER_BYTES;
    final long admissionAvailableBytes=Mini5MoePins.ADMISSION_AVAILABLE_BYTES;
    final long runtimeAvailableBytes=Mini5MoePins.RUNTIME_AVAILABLE_BYTES;
    final String workerArgument="--hepta-minicpm5-moe15b-task-v1";
    final String controlSchema="hepta.minicpm5-moe15b.control.v1";
    final String requestSchema="hepta.minicpm5-moe15b.request.v1";
    final String terminalSchema="hepta.minicpm5-moe15b.task-terminal.v1";
    final String nativeTerminalFile="minicpm5-moe15b-terminal.json";
    static Mini5MoeWorkerDescriptor forProfile(ModelProfile profile){
        if(profile==ModelProfile.MINICPM5_MOE_15B_Q3_COMPACT)return MINICPM5_MOE15B;
        throw new IllegalArgumentException("only the closed MiniCPM5 MoE15B profile has a Mini5Moe descriptor");
    }
    Mini5MoePins.FilePin[] modelFiles(){return Mini5MoePins.modelFiles();}
    void requireBundleLayout(File directory)throws Exception{Mini5MoeAssets.requireBundleLayout(directory);}
    void requireBuilt(){
        Mini5MoeModelDescriptor.requireRegisteredRuntime();
        if(workerBytes<=0||!workerSha256.matches("[0-9a-f]{64}")||forProfile(profile)!=this)
            throw new IllegalStateException("actual adaptive descriptor worker is not pinned");
    }
}
