package org.trillionnium.hepta.local;

/** Actual 0.5.4 runtime pins with the unchanged 43-member MiniCPM model identity. */
public final class Mobi054Pins {
    private Mobi054Pins() {}
    public static final String SOURCE_COMMIT="eb2589f3790ea8fb1bfa04856ef461f945fb7620";
    public static final String MODEL_SOURCE_COMMIT="61b9a2c37a702eec985703434e7e4a440a413b41";
    public static final long TARGET_PAGE_SIZE_BYTES=4096L;
    public static final boolean PORTABLE_TO_16K_PAGE_DEVICES=false;
    public static final String MODEL_MANIFEST_SHA256="83ccf0b0234649a692371f8d54155350e2b27b13bd8d4bbfa4d98ddb917de454";
    public static final String MODEL_DIRECTORY="mobi047-model";
    public static final String WORKER="libhepta_mobi054_runner.so";
    // Actual Android build pins; host compilation does not establish device qualification.
    public static final long WORKER_BYTES=1388256L;
    public static final String WORKER_SHA256="0a45a728d3cf2af597b919f94bff6475c24b376b5b36ed817f784117672ccd39";
    public static final String RUNTIME_MANIFEST_SHA256="052bc509cdc7a451a288f46f8ee5840dcaa14a000a40bf8bd707609083e8db76";
    public static final long ADMISSION_AVAILABLE_BYTES=5L<<30;
    public static final long RUNTIME_AVAILABLE_BYTES=1610612736L;
    public static final int CONTEXT_TOKENS=8192,TRAINED_TOP_K=8,BANK=256,BATCH=512,UBATCH=128,CACHE_SLOTS=8,PROMPT_CACHE_RAM_MIB=0;
    public static final class FilePin {
        public final String path,sha256;public final long bytes;
        public FilePin(String path,long bytes,String sha256){this.path=path;this.bytes=bytes;this.sha256=sha256;}
    }
    // This is the 43-member text subset of the original 45-member manifest.
    // Draft and vision files are not loaded by this adapter.
    public static FilePin[] modelFiles(){return new FilePin[]{
        new FilePin("minicpm47-les-hexagon.gguf",1662732800L,"a1e700ae07b0d46ccf06b3fc65da503ef3adaeaa149b741a3da04fb48d8f2f83"),
        new FilePin("experts-htp-tiled/conversion.json",88525L,"496c542fba33d1970d4c7ebc63bb82038a2d279f43361eecadb4772139091b7c"),
        new FilePin("experts-htp-tiled/layer_000.bin",402653184L,"39bedf69993e9a75123e5121db5e23363b5cb5f9358df1916b45592d3be0148a"),
        new FilePin("experts-htp-tiled/layer_001.bin",402653184L,"ef776315f0c1c114570658600c72f37a0cfbb8855ec4dcc38f2e2ce3b4525f7b"),
        new FilePin("experts-htp-tiled/layer_002.bin",402653184L,"668153f5f6e571ffb123170bbeaa45887186eec6072fc86cf49f24a941bb5a42"),
        new FilePin("experts-htp-tiled/layer_003.bin",402653184L,"05ed42c976ada4c25dce8f91335669ed41038ff3fa6368bddfb229364be1d978"),
        new FilePin("experts-htp-tiled/layer_004.bin",402653184L,"fad96b2bf3c4da7e5137c5d884a93fa41b884a43852d7187bd253e6efc8d5381"),
        new FilePin("experts-htp-tiled/layer_005.bin",402653184L,"2fac188aacc70eeac620f40f08d3f4ba40322e00a9b36d03f6a7de4449a7a3f7"),
        new FilePin("experts-htp-tiled/layer_006.bin",402653184L,"549683799a925890eda918cfc40b5706ecd297f4196aec5796a836aacfef16ad"),
        new FilePin("experts-htp-tiled/layer_007.bin",402653184L,"164c4feaac4c8e893626bfa8f2eefbdd74ef26eccca5c985469ea6de7512c762"),
        new FilePin("experts-htp-tiled/layer_008.bin",402653184L,"e369209e2e3b667cf1b0f2f1915e391847ba947b3acc3452d47323c4a8ad1b64"),
        new FilePin("experts-htp-tiled/layer_009.bin",402653184L,"3324d81cb74dd9aef3e857d6577a6ec80772984e14796351b05c7525eb7d7e69"),
        new FilePin("experts-htp-tiled/layer_010.bin",402653184L,"dcd5700364c1c325f693a5f8076043675b63eddb83d1fe8622259befaf382471"),
        new FilePin("experts-htp-tiled/layer_011.bin",402653184L,"2bf59007354ebd602b1042b09c1c6a2ce0d61ec27f287c62a8eff0293ca28546"),
        new FilePin("experts-htp-tiled/layer_012.bin",402653184L,"80b85bcab2c0e4364d3719c3d62174aab6d8419ed60d9cff705bae161973694b"),
        new FilePin("experts-htp-tiled/layer_013.bin",402653184L,"314fe7f4b3577d9506481e649021af06580d3dc0d855bb48f2dbe53be470a3c2"),
        new FilePin("experts-htp-tiled/layer_014.bin",402653184L,"73735ea9bf860b6e4dbb53b92c959f114787b15e9584228c0030736c43188def"),
        new FilePin("experts-htp-tiled/layer_015.bin",402653184L,"95e28b6bbc7609596850fbd3d0d82a1b98c5d95c6ab7b5ac2c960e25ce14e93d"),
        new FilePin("experts-htp-tiled/layer_016.bin",402653184L,"8ec167850ebb0344a7327f9ed095593fb8346c389125a7116cbf4b9a48452d5e"),
        new FilePin("experts-htp-tiled/layer_017.bin",402653184L,"762b6339880266f28fe25e2cb5b10bafe1b61003e30b0612ecf5c906c97c0a59"),
        new FilePin("experts-htp-tiled/layer_018.bin",402653184L,"72da8498a5d4df73db3a711560a751cb5aed7cad1e573cf30eed6c8ac19b8b79"),
        new FilePin("experts-htp-tiled/layer_019.bin",402653184L,"0caacf1ba166fd464ffc13901f0f9dfca219e59c76bd3f1b75e223c4ca90412d"),
        new FilePin("experts-htp-tiled/layer_020.bin",402653184L,"622fdf8a0f001c1e85753845bf2d58d153e5516846b8c2fab12d8cbf69688011"),
        new FilePin("experts-htp-tiled/layer_021.bin",402653184L,"f52d022dfa9c70ba0cdaff594ef7ac6a766a7dc4b75cc511a648641c55089ab4"),
        new FilePin("experts-htp-tiled/layer_022.bin",402653184L,"0f17be99d8899d5d8e2b5a41b846c8ca9c1a681f5fb4938c03cae165a10939d1"),
        new FilePin("experts-htp-tiled/layer_023.bin",402653184L,"672038bf623fe9dcfc06d6dba42d8d85bab493847d8cf15599087e93c95f98be"),
        new FilePin("experts-htp-tiled/layer_024.bin",402653184L,"faf08cbbaf9dff141f4439a0a7fac85ab69db91e17e25c622abb7969e26379de"),
        new FilePin("experts-htp-tiled/layer_025.bin",402653184L,"74360adc82ceab0b2c3b84ab8a4d80d0efc79c38c001eec71d29bd2736b42685"),
        new FilePin("experts-htp-tiled/layer_026.bin",402653184L,"85e38dd77c2cde0d63429d3c5f6e970d1fc4bf0798bbd8af10e5fd1eef564a37"),
        new FilePin("experts-htp-tiled/layer_027.bin",402653184L,"7eea92793b1409a4a00a156343fa66b8b681651d19d23de9cefe0e67901b6459"),
        new FilePin("experts-htp-tiled/layer_028.bin",402653184L,"ca124171be244b6102816da8320dae2c94da04a807b91710d5b06e04f9181a6a"),
        new FilePin("experts-htp-tiled/layer_029.bin",402653184L,"8587de267bbef8135aa584f65ca0be0f19941be4a299c6bdc0ebd54e773fcca9"),
        new FilePin("experts-htp-tiled/layer_030.bin",402653184L,"86fc95e02706f57840d0d3abb195f527027af132504276e284c7239f109f6848"),
        new FilePin("experts-htp-tiled/layer_031.bin",402653184L,"a182e7163fd55fd21f36fcaff7557afa06f76e98b3ccfbe46cb9d2af7f5c51cb"),
        new FilePin("experts-htp-tiled/layer_032.bin",402653184L,"0b4965fd84250db058071415804a76e8417c243f311ab8c4bba5711a3dff4d1f"),
        new FilePin("experts-htp-tiled/layer_033.bin",402653184L,"3ea40d0564c5c721d82d64d5f281bfe1ca800026408bec624c5e5a87a0ad2992"),
        new FilePin("experts-htp-tiled/layer_034.bin",402653184L,"63251dcf0f5f886ee8736f4ab69aa466d6e848260f31dfcb5edf3eb2f10534b1"),
        new FilePin("experts-htp-tiled/layer_035.bin",402653184L,"c4d122211a47c9a3bb88c7f642aeeb7a46f9e06dd345f5735576d022e550e91c"),
        new FilePin("experts-htp-tiled/layer_036.bin",402653184L,"e64c4ac4310263cd448350666d8cdb0e1d6ccc51d444904886727a7a8fd53ef1"),
        new FilePin("experts-htp-tiled/layer_037.bin",402653184L,"42925fb3a5fe60d616d15f55ba3cf835bcbc0bb24fadd5aac925c645f6e303e0"),
        new FilePin("experts-htp-tiled/layer_038.bin",402653184L,"4261755d79789260b162756b0358b198be8fe6a7205bbd6bf8e46ab937fcb6bd"),
        new FilePin("experts-htp-tiled/layer_039.bin",402653184L,"42c2f86ab712ab80515022159511799471a39631ac4e91630617b9256efdb6b6"),
        new FilePin("experts-htp-tiled/manifest.json",83355L,"d4feea25ede7712353b6cddb09e4ef5dc292a7e1a22238c633de4dc4bf0d2b2c")
    };}
    public static FilePin[] runtimeFiles(){return new FilePin[]{
        new FilePin("libm054-base.so",1158328L,"deb022f10db6f1b5b714835f2fdfc095c49696b4ae3caecbb42ac6aec7d4e2e7"),
        new FilePin("libm054-cpu.so",1446768L,"024cb95541e966d8d12db2ae89fbc2c8f482cfea7e7f9f7b943437635cc82bef"),
        new FilePin("libm054-hexagon.so",1431080L,"64a82f3b95e0fa795c249ee21bc1b0a7260a05631c1e6a8e231791a46c144cf4"),
        new FilePin("libm054-htp-v79.so",1374632L,"151a9ef9c33d55957fa4f90602766f055cfc3f32a740b39c706432b8d4df59cc"),
        new FilePin("libm054.so",58200L,"eb8ad35901327b8b5d15543e480067204ee11345780a80909f04e4a56c617d85"),
        new FilePin("libm054a-common.so",3873336L,"b6188a0cb6011854cd9e53617f5fb4f18f8cc5653f134b85d64d464bea617a91"),
        new FilePin("libm054a.so",4296184L,"2c951f9d387236b33055e7ba25fb7d50f85b0a835cabbad8f95e01c6ca0892c3"),
        new FilePin("libm05o.so",1168896L,"86f5f7fd370377a7108b62ab8ee00fbc3c17c3ef2bc4997e46cddcc379719c1d"),
        new FilePin("libm05t.so",972528L,"b795aeca636950c7330d3bda513a43da2ac63312455a4456225782319fe34e89"),
        new FilePin("libm54.so",1233712L,"ed3c509c0d8f26a5c5ecd0e1037a408cad9be357a351c480a95f26b967b2ab13")
    };}
    public static void requireBuilt(){
        if(WORKER_BYTES<=0||!WORKER_SHA256.matches("[0-9a-f]{64}")
                ||!RUNTIME_MANIFEST_SHA256.matches("[0-9a-f]{64}")||runtimeFiles().length!=10)
            throw new IllegalStateException("Mobi054 actual Android runtime build is not pinned");
    }
}
