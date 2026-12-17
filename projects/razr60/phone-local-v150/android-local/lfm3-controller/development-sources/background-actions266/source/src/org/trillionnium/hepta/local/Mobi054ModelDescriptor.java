package org.trillionnium.hepta.local;

import java.io.File;
import org.trillionnium.hepta.mobi048.Qwen4CompactV2Pins;
import org.trillionnium.hepta.mobi048.Qwen4Files;

/** Closed, compiled model/worker pairing. No decoder or caller-supplied constructor. */
enum Mobi054ModelDescriptor {
    MINICPM47_35B(ModelProfile.MOBI047_35B,Mobi054Pins.MODEL_DIRECTORY,
            Mobi054Pins.MODEL_SOURCE_COMMIT,Mobi054Pins.MODEL_MANIFEST_SHA256,
            Mobi054Pins.WORKER,Mobi054Pins.WORKER_BYTES,Mobi054Pins.WORKER_SHA256,
            "--hepta-mobi054-task-v1","hepta.mobi054.ubatch128.cache0.checkpoint0.control.v1",
            "hepta.mobi054.ubatch128.cache0.checkpoint0.request.v1",
            "hepta.mobi054.ubatch128.cache0.checkpoint0.task-terminal.v1","mobi054-terminal.json",
            Mobi054Pins.ADMISSION_AVAILABLE_BYTES,Mobi054Pins.RUNTIME_AVAILABLE_BYTES),
    QWEN4_Q3_V2(ModelProfile.QWEN4_Q3_V2,Qwen4CompactV2Pins.BUNDLE_RELATIVE,
            Qwen4CompactV2Pins.REVISION,Qwen4CompactV2Pins.MANIFEST_SHA,
            "libhepta_qwen4_054_runner.so",1468840L,
            "68d7b6557baec82f4b419951d72764dcd67426863af1165409e5bc44de660281",
            "--hepta-qwen4-054-task-v1","hepta.qwen4.054.ubatch128.cache0.checkpoint0.control.v1",
            "hepta.qwen4.054.ubatch128.cache0.checkpoint0.request.v1",
            "hepta.qwen4.054.ubatch128.cache0.checkpoint0.task-terminal.v1","qwen4-054-terminal.json",
            8421225472L,1610612736L);

    final ModelProfile profile;
    final String modelDirectory,modelSourceCommit,modelManifestSha256,worker,workerSha256,
            workerArgument,controlSchema,requestSchema,terminalSchema,nativeTerminalFile;
    final long workerBytes,admissionAvailableBytes,runtimeAvailableBytes;
    private Mobi054ModelDescriptor(ModelProfile profile,String modelDirectory,String modelSourceCommit,
            String modelManifestSha256,String worker,long workerBytes,String workerSha256,String workerArgument,
            String controlSchema,String requestSchema,String terminalSchema,String nativeTerminalFile,
            long admissionAvailableBytes,long runtimeAvailableBytes){
        this.profile=profile;this.modelDirectory=modelDirectory;this.modelSourceCommit=modelSourceCommit;
        this.modelManifestSha256=modelManifestSha256;this.worker=worker;this.workerBytes=workerBytes;
        this.workerSha256=workerSha256;this.workerArgument=workerArgument;this.controlSchema=controlSchema;
        this.requestSchema=requestSchema;this.terminalSchema=terminalSchema;this.nativeTerminalFile=nativeTerminalFile;
        this.admissionAvailableBytes=admissionAvailableBytes;this.runtimeAvailableBytes=runtimeAvailableBytes;
    }
    static Mobi054ModelDescriptor forProfile(ModelProfile profile){
        for(Mobi054ModelDescriptor value:values())if(value.profile==profile)return value;
        throw new IllegalArgumentException("model profile has no compiled Mobi054 descriptor");
    }
    Mobi054Pins.FilePin[] modelFiles(){
        if(this==MINICPM47_35B)return Mobi054Pins.modelFiles();
        if(this==QWEN4_Q3_V2){
            Qwen4Files.Pin[] source=Qwen4CompactV2Pins.payloads();
            Mobi054Pins.FilePin[] result=new Mobi054Pins.FilePin[source.length];
            for(int i=0;i<source.length;i++)result[i]=new Mobi054Pins.FilePin(source[i].path,source[i].bytes,source[i].sha);
            return result;
        }
        throw new IllegalStateException("model file contract unavailable");
    }
    void requireBundleLayout(File directory)throws Exception{
        if(this==MINICPM47_35B){Mobi054Assets.requireBundleLayout(directory);return;}
        if(this==QWEN4_Q3_V2){Qwen4GeneralAssets.requireBundleLayout(directory);return;}
        throw new IllegalStateException("model layout contract unavailable");
    }
    void requireBuilt(){
        Mobi054Pins.requireBuilt();
        if(workerBytes<=0||!workerSha256.matches("[0-9a-f]{64}")||forProfile(profile)!=this)
            throw new IllegalStateException("actual descriptor worker is not pinned");
    }
}
