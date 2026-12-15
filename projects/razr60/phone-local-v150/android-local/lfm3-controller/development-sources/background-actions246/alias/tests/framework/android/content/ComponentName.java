package android.content;
public class ComponentName {private final String p,c;public ComponentName(String p,String c){this.p=p;this.c=c;}
 public String flattenToString(){return p+"/"+c;}public String flattenToShortString(){return flattenToString();}
 public String getPackageName(){return p;}public String getClassName(){return c;}
 public static ComponentName unflattenFromString(String s){int at=s==null?-1:s.indexOf('/');if(at<1||at==s.length()-1)return null;
  String p=s.substring(0,at),c=s.substring(at+1);return new ComponentName(p,c.startsWith(".")?p+c:c);}
 public boolean equals(Object o){return o instanceof ComponentName&&p.equals(((ComponentName)o).p)&&c.equals(((ComponentName)o).c);}
 public int hashCode(){return 31*p.hashCode()+c.hashCode();}}
