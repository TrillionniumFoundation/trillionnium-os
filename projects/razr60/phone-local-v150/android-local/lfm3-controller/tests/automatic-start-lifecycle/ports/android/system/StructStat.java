package android.system;
public final class StructStat {
    public final long st_dev,st_ino,st_size,st_mtime,st_ctime,st_nlink;
    public final int st_uid,st_gid,st_mode;
    public StructStat(long d,long i,int m,long n,int u,int g,long z,long mt,long ct){
        st_dev=d;st_ino=i;st_mode=m;st_nlink=n;st_uid=u;st_gid=g;st_size=z;st_mtime=mt;st_ctime=ct;
    }
}
