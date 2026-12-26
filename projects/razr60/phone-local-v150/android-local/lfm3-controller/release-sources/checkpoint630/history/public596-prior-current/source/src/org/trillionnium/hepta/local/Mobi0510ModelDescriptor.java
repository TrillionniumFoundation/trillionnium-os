package org.trillionnium.hepta.local;

import java.io.File;

/** Closed MiniCPM pairing. Qwen4 remains exclusively on its original 0.5.4 adapter. */
enum Mobi0510ModelDescriptor {
    MINICPM47_35B;
    final ModelProfile profile=ModelProfile.MOBI047_35B;
    final String modelDirectory=Mobi0510Pins.MODEL_DIRECTORY;
    final String modelSourceCommit=Mobi0510Pins.MODEL_SOURCE_COMMIT;
    final String modelManifestSha256=Mobi0510Pins.MODEL_MANIFEST_SHA256;
    final String worker=Mobi0510Pins.WORKER,workerSha256=Mobi0510Pins.WORKER_SHA256;
    final long workerBytes=Mobi0510Pins.WORKER_BYTES;
    final long admissionAvailableBytes=Mobi0510Pins.ADMISSION_AVAILABLE_BYTES;
    final long runtimeAvailableBytes=Mobi0510Pins.RUNTIME_AVAILABLE_BYTES;
    final String workerArgument="--hepta-mobi0510-adaptive-task-v1";
    final String controlSchema="hepta.mobi0510.adaptive.control.v1";
    final String requestSchema="hepta.mobi0510.adaptive.request.v1";
    final String terminalSchema="hepta.mobi0510.adaptive.task-terminal.v1";
    final String nativeTerminalFile="mobi0510-terminal.json";
    static Mobi0510ModelDescriptor forProfile(ModelProfile profile){
        if(profile==ModelProfile.MOBI047_35B)return MINICPM47_35B;
        throw new IllegalArgumentException("only the closed MiniCPM47 profile has a Mobi0510 descriptor");
    }
    Mobi0510Pins.FilePin[] modelFiles(){return Mobi0510Pins.modelFiles();}
    void requireBundleLayout(File directory)throws Exception{Mobi0510Assets.requireBundleLayout(directory);}
    void requireBuilt(){
        Mobi0510Pins.requireBuilt();
        if(workerBytes<=0||!workerSha256.matches("[0-9a-f]{64}")||forProfile(profile)!=this)
            throw new IllegalStateException("actual adaptive descriptor worker is not pinned");
    }
}
