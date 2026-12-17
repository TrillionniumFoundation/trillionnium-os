package android.system;

/** Test-only lstat observations with an explicit second-read race port. */
public final class Os {
    public static StructStat first,second;
    public static int calls;
    public static boolean throwRead;
    public static void bind(StructStat one,StructStat two){first=one;second=two;calls=0;throwRead=false;}
    public static StructStat lstat(String path){
        if(throwRead)throw new IllegalStateException("fixture lstat denied");
        calls++;return calls==1||second==null?first:second;
    }
}
