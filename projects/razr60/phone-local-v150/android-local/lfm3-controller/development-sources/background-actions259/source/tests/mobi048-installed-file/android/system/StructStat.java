package android.system;

/** Test-only scalar port; production is compiled against the real API36 SDK. */
public final class StructStat {
    public long st_dev, st_ino, st_size, st_mtime, st_ctime, st_nlink;
    public int st_uid, st_gid, st_mode;
    public StructStat(long dev,long ino,int mode,long links,int uid,int gid,long size,long mtime,long ctime){
        st_dev=dev;st_ino=ino;st_mode=mode;st_nlink=links;st_uid=uid;st_gid=gid;st_size=size;st_mtime=mtime;st_ctime=ctime;
    }
    public StructStat copy(){return new StructStat(st_dev,st_ino,st_mode,st_nlink,st_uid,st_gid,st_size,st_mtime,st_ctime);}
}
