package org.trillionnium.hepta.local;

/** Build-generated immutable module pins; an unfinished module is not runnable. */
final class LiteRt021Pins {
    static final boolean BUILT=true;
    static final String SDK_VERSION="0.21.0";
    static final String ENTRY_CLASS="org.trillionnium.hepta.litert021module.LiteRtModule";
    static final String MODULE="module.jar";
    static final String MODULE_SHA256="5cd4a438dabd96fb337b10da3d6a79a7f23dbe469b2a687ad6ffe0c6ee3a2a42";
    static final class Pin {
        final String path,sha256;final long bytes;
        Pin(String path,long bytes,String sha256){this.path=path;this.bytes=bytes;this.sha256=sha256;}
    }
    static final Pin[] FILES=new Pin[]{
        new Pin("module.jar",3136393L,"5cd4a438dabd96fb337b10da3d6a79a7f23dbe469b2a687ad6ffe0c6ee3a2a42"),
        new Pin("native/libLiteRt.so",8660792L,"266fee9eb93ff340dd92eda0c8f032683653bef89a8c6c47b22b17711ba67e52"),
        new Pin("native/libLiteRtClGlAccelerator.so",4218336L,"3e16a192adf3388686c116f2923e2122d872ca118693e1bab47f52df067d7b4b"),
        new Pin("native/liblitert_jni.so",237240L,"62ec6fa2d7128e4d8e3e1c5c5e71f15c329af8268052ecd1500027b067df3ca0"),
        new Pin("native/liblitertlm_jni.so",10005600L,"4180e9a025a2e527d0fa4e3f81a43127e6b3645e4e3f2bd591e0c2efc368d189")
    };
    static void requireBuilt(){LiteRt021Contract.require(BUILT&&MODULE_SHA256.matches("[0-9a-f]{64}")&&FILES.length==5,"pinned LiteRT module is not built");}
    private LiteRt021Pins(){}
}
