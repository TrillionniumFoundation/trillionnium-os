package android.system;
import java.nio.file.*;import java.io.*;
/** Synthetic descriptor-stat adapter; data bytes are read by real FileInputStream. */
public final class Os {private static String current;public static int lstats,fstats;
 public static StructStat lstat(String p)throws IOException {current=p;lstats++;return stat(p);}
 public static StructStat fstat(FileDescriptor fd)throws IOException {if(!fd.valid()||current==null)throw new IOException("synthetic invalid fd");fstats++;return stat(current);}
 private static StructStat stat(String p)throws IOException {Path x=Paths.get(p);StructStat s=new StructStat();s.st_dev=1;s.st_ino=p.hashCode()&0xffffffffL;
  s.st_mode=Files.isRegularFile(x)?0100644:0;s.st_uid=1000;s.st_gid=1000;s.st_size=Files.size(x);
  long m=Files.getLastModifiedTime(x).toMillis();s.st_mtim=new StructTimespec(m/1000,(m%1000)*1000000);s.st_ctim=new StructTimespec(s.st_mtim.tv_sec,s.st_mtim.tv_nsec);return s;}}
