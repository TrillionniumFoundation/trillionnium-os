package org.trillionnium.hepta.local;
/** Actual independent Android worker pins; device and business qualification remain pending. */
public final class Mini5MoePins {
    private Mini5MoePins(){}
    public static final String SOURCE_COMMIT=Mini5MoeModelDescriptor.SOURCE_COMMIT;
    public static final String MODEL_SOURCE_COMMIT=Mini5MoeModelDescriptor.MODEL_REVISION;
    public static final String MODEL_MANIFEST_SHA256=Mini5MoeModelDescriptor.MANIFEST_SHA256;
    public static final String MODEL_DIRECTORY=Mini5MoeModelDescriptor.MODEL_DIRECTORY;
    public static final String WORKER=Mini5MoeModelDescriptor.WORKER;
    public static final long TARGET_PAGE_SIZE_BYTES=4096L;
    public static final long ADMISSION_AVAILABLE_BYTES=6656L*1048576L,RUNTIME_AVAILABLE_BYTES=1610612736L;
    public static final String RUNTIME_MANIFEST_SHA256="780c6ee847caaed0981488aab9bbaa90c5d4012c98917f941b35cb3782d91c9b";
    public static final boolean ADAPTIVE_WORKER_BOUND=true;
    public static final long WORKER_BYTES=1543824L;
    public static final String WORKER_SHA256="dc115da6112a1bed57e092ddd741d819cde95deb29686e4e22a970eea289f1b9";
    public static final class FilePin {
        public final String path,sha256;public final long bytes;
        public FilePin(String p,long n,String h){path=p;bytes=n;sha256=h;}
    }
    public static FilePin[] modelFiles(){return new FilePin[]{
        new FilePin("experts-htp-tiled/layer_001.bin",216268800L,"bfcea4c6f679397793a44520687f86ed98ac9fff3492a3f12c44785f6110381e"),
        new FilePin("experts-htp-tiled/layer_002.bin",216268800L,"d44ffef8d4d10164c37388bde3ce59c61dd82cdf2f9af2ee22e1bb6bd72fab0f"),
        new FilePin("experts-htp-tiled/layer_003.bin",216268800L,"ba5026f7f31e1a3a78a7d7227bc6015716bad89646893b0335f03a59dcba0429"),
        new FilePin("experts-htp-tiled/layer_004.bin",216268800L,"bc73d42b74f1b98cabe9140f6af4fe3f3d5fd1a029779174d2ee41cc3953c067"),
        new FilePin("experts-htp-tiled/layer_005.bin",216268800L,"d68b69c4da32293bcf9ed279329bd82bc1d2bb0f16544dd1d791e0c3ff8c05c7"),
        new FilePin("experts-htp-tiled/layer_006.bin",216268800L,"2e780ea0f67f33bae50a3685945e786f54702c0b3618946675c2c0ecb8dac73a"),
        new FilePin("experts-htp-tiled/layer_007.bin",216268800L,"b264b9fdcdc13527c37caaa21465cb8a6133e837272da72fb7c3fcd302c5e057"),
        new FilePin("experts-htp-tiled/layer_008.bin",216268800L,"fc8e3a65f553974361dc8eebc0c451f1a27a721e4fff9a9c190f13bc531d7413"),
        new FilePin("experts-htp-tiled/layer_009.bin",216268800L,"08df7cee1b007a3c08938395233382c0b366b077b084c20d44031995f74bd30b"),
        new FilePin("experts-htp-tiled/layer_010.bin",216268800L,"1d48796042965e43aea315274def238971317c05a32ad8a0e6ba81aaeb6a7a0a"),
        new FilePin("experts-htp-tiled/layer_011.bin",216268800L,"9ca47938c59453e8a21132cfadcedc53f585ea10fa75a74b36676ac0560a1117"),
        new FilePin("experts-htp-tiled/layer_012.bin",216268800L,"6da02d2c503080b3e9598935b035606197e010f0665b859156331e0dbee87c8b"),
        new FilePin("experts-htp-tiled/layer_013.bin",216268800L,"0a54ec482c0cebbe126a4d51509df7c5685698d7f5862cef5ae24b319b3ce9fa"),
        new FilePin("experts-htp-tiled/layer_014.bin",216268800L,"5fa78eb69ba0c79eb03a54c6d67d3227f8240a00cf5b76e7eb7529b66deef7f0"),
        new FilePin("experts-htp-tiled/layer_015.bin",216268800L,"4bd7b3ef29b7dfedba593dd2db62958b4e1f6684e9898ce83a85aa1869ed89da"),
        new FilePin("experts-htp-tiled/layer_016.bin",216268800L,"afc0de5b5ae5a997aa4ec772897e8b238c8eda1dc3d3a01c893525b8fa23e002"),
        new FilePin("experts-htp-tiled/layer_017.bin",216268800L,"9cc3ac7d5ada363935e6652b0f4bf1b9a5c64f59bbe9476194dea00a1f4c464e"),
        new FilePin("experts-htp-tiled/layer_018.bin",216268800L,"72bdc6f64518a33e60746d238fbdebdf5b18d67705ef7c3d0dd5bac782a5254e"),
        new FilePin("experts-htp-tiled/layer_019.bin",216268800L,"8761aeb33ac22ff0a25d9d910e14cb23e4ab2cbecbea6aa24b93401bdd04fb5d"),
        new FilePin("experts-htp-tiled/layer_020.bin",216268800L,"895df8457d84a0b3150e59a57a739ad11b9b39205a09b1ae8e4134eedc81650d"),
        new FilePin("experts-htp-tiled/layer_021.bin",216268800L,"1f44fb213a1ca437af584f14a54d73ef9f58e74c7c3f761e7dea9f446742741f"),
        new FilePin("experts-htp-tiled/layer_022.bin",216268800L,"7d10e08f242898735af834f61ed1a5a98723f7638aef5ccfdd3da98cc611e326"),
        new FilePin("experts-htp-tiled/layer_023.bin",216268800L,"87bfa66e5aab455bc91eb40f694ef718ea827be9907101783ecf7590017d7b63"),
        new FilePin("experts-htp-tiled/layer_024.bin",216268800L,"6f747c7dd97af73da78f477ef6c10d80e14173853c14616d341a7ff6ba9cebf7"),
        new FilePin("experts-htp-tiled/layer_025.bin",216268800L,"de70d14f0a8646fa21174c92811fe7e2a5e24c0a296ec6eac0c8f2b217c38b53"),
        new FilePin("experts-htp-tiled/layer_026.bin",216268800L,"2deb21f8a13f1c38af4177d539ee69fc1a76c5c7905265dc98e2f8f830dbc123"),
        new FilePin("experts-htp-tiled/layer_027.bin",216268800L,"6ddae13e63df982d1397875414c354c6915a1b08ade9d0c787e53e37503a1f39"),
        new FilePin("experts-htp-tiled/manifest.json",148393L,"eb5663e3e414b495edfbe570f3fff7969f4da447d4ec62403a85a8e40e22e839"),
        new FilePin("minicpm5-les-hexagon.gguf",986587680L,"e92a5cdc9b483e4e1d87225f6facbacb1c66822973acdfd1c6a966d4dd6970be"),
    };}
    public static FilePin[] runtimeFiles(){return new FilePin[]{
        new FilePin("libm511-base.so",1161064L,"71a94e00336a3a70fc210c7cc4636b16952e3251a5e3b5d12d25cb25c3a111a8"),
        new FilePin("libm511-cpu.so",1450832L,"ee591c96e151a00a3424598c40fb5df4003daa13f2f9fa8fd974c0c690920db0"),
        new FilePin("libm511-hexagon.so",1505672L,"9faf0e2f55a9aceb52cfe330de4e5811f54aad233fb2ffc24b16afe86b7f3a0c"),
        new FilePin("libm511-htp-v79.so",1504328L,"e605f3a8284940357256c216aafe4c4dff974ac7dec296b25deed2ec271d5316"),
        new FilePin("libm511.so",58344L,"e83721e8808baa6a332ad64c1bf0089591b49c7c652b8be14e3bd01d9f5f936e"),
        new FilePin("libm511a-common.so",3967264L,"bb973d9fc7478c2b4bab754a02c60a986b4ed67477ed898c5ab1db59b0e03f37"),
        new FilePin("libm511a.so",5135512L,"cb904fd44d75882c80bd9ca251f6b3bb2d129221fa614e45b48057863aa49472"),
        new FilePin("libm511o.so",1168928L,"d556525f6d2a160a62adbe313a7fedf8ae742299d1b988faf6f5bf318bd036d5"),
        new FilePin("libm511t.so",972760L,"7ff890ef32239404933a6a888a097f1583d340393b649b93257368ef740d367c"),
        new FilePin("libm55.so",1233712L,"9593d3bb70ebbd3560b7d0950e5f15118529a55e13a3e60e46d12ec1a36a3466"),
    };}
    public static void requireBuilt(){
        if(!ADAPTIVE_WORKER_BOUND||WORKER_BYTES<=0||!WORKER_SHA256.matches("[0-9a-f]{64}")
                ||runtimeFiles().length!=10||modelFiles().length!=29)
            throw new IllegalStateException("independent Android Mini5 worker has not been bound");
    }
}
