package org.trillionnium.hepta.local;

/** Separate, explicit model-only VLM profile; never changes the text model catalogue. */
public final class UiVenusPins {
    private UiVenusPins() {}
    public static final String WORKER="libhepta_ui_venus_runner.so";
    public static final String WORKER_SHA="cbb0ab2776c38476291e125fe855b495c500246dd82072ca8e6283e03d03f189";
    public static final long WORKER_BYTES=59200L;
    public static final String MODEL_DIRECTORY="ui-venus-model";
    public static final String MODEL_REPO="bartowski/UI-Venus-2-9B-GGUF";
    public static final String MODEL_REVISION="3d2022e8bbe1fb95f12ca530a9d6ef063807d593";
    public static final String PROFILE="ui-venus2-9b-q4_0-f16-mmproj";
    public static final String SDK_COMMIT="4049bea75d67e4e4c5b376baba7da3c4f5990c53";
    public static final String LLAMA_COMMIT="56354d960f6da37d0de1d52f3cc5254b24298423";
    public static final String TEMPLATE_SHA="4a3d47f53cc133e5dc859e9532fcb74baf0459ef426b8f107a3ac6e5926533e5";
    public static final String OFFICIAL_REVISION="6d5f8baf3d28868b3e32fefa9da501e99964a8c5";
    public static final String OFFICIAL_FILE_SHA="7210de8fbe52a6f02d2eacf022050a8c32b4886e453039b204c6400592c01375";
    public static final String OFFICIAL_SYSTEM_SHA="627c1f85167d72994d7d3c9da686456d1e9fd0eb3c8438605a1a8596f6e5efa3";
    public static final int CONTEXT=8192, MAX_TOKENS=1024;
    public static final long DEADLINE_MS=300000L, MIN_AVAILABLE_BYTES=8L*1024*1024*1024;
    public static final class FilePin {
        public final String name,sha256; public final long bytes;
        FilePin(String name,long bytes,String sha){this.name=name;this.bytes=bytes;this.sha256=sha;}
    }
    public static FilePin[] models(){return new FilePin[]{
        new FilePin("UI-Venus-2-9B-Q4_0.gguf",5482832672L,"2e881d6e74899b47b1f0c9052abeeb0a7ff55913dfb18d942a3de3cadb3d1adb"),
        new FilePin("mmproj-UI-Venus-2-9B-f16.gguf",918165664L,"6ef77c3bf87391664be7cd71c595352e7281dabe52f24e961e2deace550f3af2")};}
    public static FilePin[] sdk(){return new FilePin[]{
        new FilePin("libgeniex.so",5191872L,"5f0f73a3f3e48a36dd0f8e77754121dfd74d68f13a7fa82ce59b55ff78c33b8c"),
        new FilePin("libgeniex_plugin_llama_cpp.so",367776L,"ff120065363d4166b826dcb21343adf0351ac30298b342d8527fecd114413e43"),
        new FilePin("libggml-base.so",1064976L,"4c13ee2d24b9783c95946944681976b6e0f074af16ff8276d26e90e33f1ff0ff"),
        new FilePin("libggml-cpu.so",898688L,"b4dcf0ef76f5cf7f9b912e0abb8de3538dbfa59bf04e6078d9d6c822ed137ead"),
        new FilePin("libggml-hexagon.so",1177864L,"fecd2378fe3cfb27c72fb0a87befe2233d3fb338623ec87d2fb664e76aba9c25"),
        new FilePin("libggml-htp-v79.so",1856564L,"6e833345dc8f7d324b1544dabb960b1d187b8ca0961e0d1a1fe31b61b25ee350"),
        new FilePin("libggml-opencl.so",4829432L,"28dd8cf3a83b1deade63734140dcbb76821dfa8f0240bc03e610bae1d60b7a8e"),
        new FilePin("libggml.so",30480L,"a20514e249b324a609e8c3664d1518bf2c64c542085dcaf258f75b40fb0f5d47"),
        new FilePin("libllama-common.so",4347192L,"d30c9ba96dac79cd8f21537215314452e07058a438b4dcce0366ded103d8a512"),
        new FilePin("libllama.so",4452696L,"5a023502fa2d897a52e8eac74aadb587320480ad91efb02abc4acdd0d289e7a0"),
        new FilePin("libmtmd.so",2080200L,"a9fb2999e0c44ec30c404de18ceea4f371021795db472788560c6d694f3a6cee")};}
    public static boolean workerQualified(){return WORKER_BYTES>0 && WORKER_SHA.matches("[0-9a-f]{64}");}
}
