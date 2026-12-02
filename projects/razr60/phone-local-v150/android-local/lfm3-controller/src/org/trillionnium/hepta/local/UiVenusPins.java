package org.trillionnium.hepta.local;

/** Separate, explicit model-only VLM profile; never changes the text model catalogue. */
public final class UiVenusPins {
    private UiVenusPins() {}
    public static final String WORKER="libhepta_ui_venus_runner.so";
    public static final String WORKER_SHA="240c10cd428e72cb7361c1d022734327748eacdbaf070951d7f7d688136dd95c";
    public static final long WORKER_BYTES=58208L;
    public static final String MODEL_DIRECTORY="ui-venus-model";
    public static final String MODEL_REPO="bartowski/UI-Venus-2-9B-GGUF";
    public static final String MODEL_REVISION="3d2022e8bbe1fb95f12ca530a9d6ef063807d593";
    public static final String PROFILE="ui-venus2-9b-q4_0-f16-mmproj";
    public static final String SDK_COMMIT="cbc93b313d6524b056d67975b8cc9f1f9977727b";
    public static final String LLAMA_COMMIT="93cf736a8d1d46aa922e27eb64aa712bcd5ebc30";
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
        new FilePin("libgeniex.so",19681664L,"1652df8156ed62d3a53925a95011d396f43fba73f1be1af1e037798d680e3c78"),
        new FilePin("libgeniex_plugin_llama_cpp.so",472368L,"7d93516eea9527c6bc30951344d341b9da1159e8ea1cb39dd2c3818061bf3a29"),
        new FilePin("libggml-base.so",3578280L,"cbbbca93f6589a31775e672717252f63295e7e30134aa777f6aad6b606d7585a"),
        new FilePin("libggml-cpu.so",954144L,"d7314604884aaddaf7c55f1543c7c2f47fffb0d9aad02ce4e542e8bbe027bee4"),
        new FilePin("libggml-hexagon.so",5106816L,"2172ec6e65b7af12c7a7d37429febc95301bd03aa7a9909b8f6157caae2c7a72"),
        new FilePin("libggml-htp-v79.so",985960L,"885c9d866020d79df8d7ab2e4695bd537d468b6284bf607b18d8c5a0389fcd41"),
        new FilePin("libggml-opencl.so",8582528L,"aef3287aa7cd07b256a807ecc9899c4a3c39b8d7e73594c81dccf01ba5d669d5"),
        new FilePin("libggml.so",41120L,"fd0dd10151ee1c48aebeb72475ba62d1773ee9a87cc2159097c16750437a957a"),
        new FilePin("libllama-common.so",6403792L,"13ff05ebb1f4fc191a179b1cf889cdef764358d41b227bc57dbe5a4483432333"),
        new FilePin("libllama.so",5904288L,"31812161a8943180384c5446a2eee98877727d299d23163ee4598896c185868d"),
        new FilePin("libmtmd.so",1871104L,"8c9bd8ef3ef09057c9bd314d070b507eacd0ded0fbff5a653b38b8e40ab9ef1f"),
        new FilePin("libomp.so",1234864L,"b0b507bb9e89360304272ba335d5fb2f6661f88842c2b3c749474cb7b8acda76")};}
    public static boolean workerQualified(){return WORKER_BYTES>0 && WORKER_SHA.matches("[0-9a-f]{64}");}
}
