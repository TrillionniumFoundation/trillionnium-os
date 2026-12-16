package org.trillionnium.hepta.mobi048;

/** Fixed public model metadata, not a claim that weight bytes or NPU are qualified.
 * The original 048/Qwen4PayloadPins and every MiniCPM identity are unchanged.
 * Generated from the fixed ModelScope revision and its SHA256SUMS/manifest.
 */
public final class Qwen4CompactV2Pins {
    public static final String PROFILE="qwen4-35b-a3b-q3k-compact-v2-mobi054";
    public static final String REPOSITORY="fengerhu1/Qwen4-35B-A3B-gguf-hexagon-q3k-compact";
    public static final String REVISION="b0f7ffef3b2d3cd0f4a31302743143461c519a7b";
    public static final String SOURCE_ORIGIN="https://modelscope.cn/models/";
    public static final String BUNDLE_RELATIVE="mobi054-qwen4-model/q3k-compact-v2";
    public static final String ARCHITECTURE="qwen4exp";
    public static final String LAYOUT="hexagon-tiled-q3k-compact-v1";
    public static final String MANIFEST_SHA="2e1c1fdb8d4669b89460f1fede0e4452d573143ac3cad8787d589a41f522dffc";
    public static final String MODEL_SHA="944068e329925dd0464acd5de9926478df389358bfff83e3fdce5c323bca1984";
    public static final String DRAFT_SHA="01c0d9fec79f6fb0962881ec125167c88c07a731c398ee96e1029b339602051d";
    public static final long MODEL_BYTES=13408242336L,DRAFT_BYTES=297431168L,TOTAL_BYTES=27547187520L;
    public static final int MEMBERS=43,LAYERS=40,EXPERTS=256,TOP_K=8;
    // A downloaded draft is not permission to enable DFlash on v79. The initial
    // runtime contract explicitly disables speculation until separately measured.
    public static final boolean INITIAL_DRAFT_ENABLED=false;
    static final Qwen4Files.Pin[] FILES={
        new Qwen4Files.Pin("experts-htp-tiled/layer_000.bin",346030080L,"3214eede63c9a0b0df587fc9145a77f407a414819632a62dd68a0051e6ea3a07"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_001.bin",346030080L,"3cbe142153371c2640203831920728d996ec3523279028b5b343e096f7456841"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_002.bin",346030080L,"69a9b766574f2aafe0107dcf6763192441876f3b3bd69c54a429574451e2dfe0"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_003.bin",346030080L,"186e670d0153bd4cd13d13e9f8e3ec9197dde68ffd7dd05b8dec663e103b3533"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_004.bin",346030080L,"40c6fdd96cdbdd33ec5b938762e1a780a0d6343612ab5de0c376bf540e791670"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_005.bin",346030080L,"6635907cbea51b9dab7712ec22857f7bb2850842927d59ab4e251e9a9e1b5c0c"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_006.bin",346030080L,"75966c21cb17b4d1a3f5cda88678884d12025dcff79276db2875284932eea1ba"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_007.bin",346030080L,"e06be06a47fab283c1df964c61f7603b9e725723aa04aac9eb8e05f2d83c85a1"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_008.bin",346030080L,"a86d878ae5d29048755a81cf2795a3b12cb719946a8512cd12010bf73e3a2e0e"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_009.bin",346030080L,"345a90aca1872fdac06d4581912109655257bb7a826896c7d0146dca2bd42b6d"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_010.bin",346030080L,"07f18d41d5668ee8de05d2d8382ab2f7a50b63afed037f06473c648eda3012a6"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_011.bin",346030080L,"c6f650dbb6588e728064f6a7289129d3dd98a2a6628c613ffde96a3b34a9cb07"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_012.bin",346030080L,"7df532b1c39d1eab441291c4f58c95355563a0627ff446dced480a211190495d"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_013.bin",346030080L,"3a3a4440f25b4cee9f365b7e9abdbc448ced97c9f63e63d563a541a572b0c7e2"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_014.bin",346030080L,"1f423ea1d1710b0fd66c5c944127efea1cd7b3971a59a3b0d42c7e8767e6903c"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_015.bin",346030080L,"c12826e95eba3bebfa2a33c4367d22eed292f27f62ac57851f934695d2548853"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_016.bin",346030080L,"3afca306cedb4f336757bbcdde1fcfe10f04a15a3d5847f23fd686e5ee818231"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_017.bin",346030080L,"fcfbc6e20c5828dd17148c08e72093349fc07861c8cbd5de95aa90a0af817ea4"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_018.bin",346030080L,"c85ade429d7adb272f6ec7e11cef8ff5c2a6ae1229deaabaeeb819a6825c8fe7"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_019.bin",346030080L,"dfe8940803764d1c6c2622845e302f16de27c9114400bb7ea424a4d06f321c20"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_020.bin",346030080L,"b7333dcaaf8c96e73321d559a4ddad601e706ec72632eb1668369a5be3edf668"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_021.bin",346030080L,"ac015522652d0ac0b7133379b0670e916c5c2559fba7219c6a3a39b295f7b6df"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_022.bin",346030080L,"5ec3f37fe433759a2f9a102ca7f4f8491d2b81722dfb7aa03de753ae712eb78d"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_023.bin",346030080L,"9b1fc96adef6a49bbfabcb9be4be7a1aac55e89f88e23298a1aa3ceb993c4efe"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_024.bin",346030080L,"cbbc92c6b700078c8d72e7019dd1d07afd0a603563863775730428175e4e2301"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_025.bin",346030080L,"85aacda29c23e397c6ffc246eac868c808f46e5d5bb5b9a9f8396210fa711894"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_026.bin",346030080L,"0ca70b3cdbfe83f94578b4dff7a2b91e092e5049a5c4ecad98ef734ca73ad433"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_027.bin",346030080L,"e6a62b803b26bb91977478ddc22eb2ec9dac0bd4da1bc7a03abe956fcee5be55"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_028.bin",346030080L,"bf1c02e8a397fe8096d14255aef953df4142b13f6827625ab700eb704b0063aa"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_029.bin",346030080L,"f1baff4f6e030db917eac8c28586ade45b20cd7add315917560aa38807683aad"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_030.bin",346030080L,"bdb14545ccf2ed6fb6b791a882e8c2e177aa865aab8a3942ac8757301836c991"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_031.bin",346030080L,"9bbc985488046bc98162d939b4776622a97594e702fc4631dd4b452f2319a58e"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_032.bin",346030080L,"d2423111f2912f4e2c3fbde2b8efa2fa1512432b385efea820351e5879022700"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_033.bin",346030080L,"e91c52ec7b28603ebc59c47350c8878ea0d05c6a537d611ed8110756258740dd"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_034.bin",346030080L,"58408f38bba46db28369747018f5db0507f89277f6f0ffd33b37e075732e5d61"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_035.bin",346030080L,"f975193227b7cdf49c275c6baed0004d2fac4847de0a4fa119a363c73154dbb6"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_036.bin",346030080L,"5029c3411e78945099d70a46244d97a87d2d638dd50e6855b082c21bde02045b"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_037.bin",346030080L,"8e5797752935f86934be755e36487d997500f8993f305633bd6edb35a2571f78"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_038.bin",346030080L,"1a247d0146e1bf3c982d48d7f4484396c4e2fa6de99c971aff3240e0df573969"),
        new Qwen4Files.Pin("experts-htp-tiled/layer_039.bin",346030080L,"42cafbdc7f033cf287c46588ba7ab60f90589f942919651ce7c5185289c354df"),
        new Qwen4Files.Pin("experts-htp-tiled/manifest.json",310816L,"2e1c1fdb8d4669b89460f1fede0e4452d573143ac3cad8787d589a41f522dffc"),
        new Qwen4Files.Pin("models/Qwen4-35B-A3B-Dflash2-Q4_0.gguf",297431168L,"01c0d9fec79f6fb0962881ec125167c88c07a731c398ee96e1029b339602051d"),
        new Qwen4Files.Pin("models/qwen4-les-hexagon.gguf",13408242336L,"944068e329925dd0464acd5de9926478df389358bfff83e3fdce5c323bca1984"),
    };
    public static Qwen4Files.Pin[] payloads(){return FILES.clone();}
    private Qwen4CompactV2Pins(){}
}
