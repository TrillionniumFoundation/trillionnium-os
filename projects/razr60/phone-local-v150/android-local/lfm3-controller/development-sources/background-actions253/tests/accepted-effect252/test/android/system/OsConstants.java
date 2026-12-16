package android.system;
/** Linux HOST constants; the bridge uses real syscalls for each operation. */
public final class OsConstants {
    public static final int ENOENT=2,O_RDONLY=0,O_WRONLY=1,O_CREAT=64,O_EXCL=128,O_NOFOLLOW=131072,O_CLOEXEC=524288;
    public static boolean S_ISDIR(int mode){return (mode&0170000)==0040000;}
    public static boolean S_ISREG(int mode){return (mode&0170000)==0100000;}
}
