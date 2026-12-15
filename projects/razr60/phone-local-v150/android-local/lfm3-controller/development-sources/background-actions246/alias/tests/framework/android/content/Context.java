package android.content;
public class Context {
 public static final String USER_SERVICE="user";
 public android.content.pm.PackageManager packages;public android.os.UserManager users;public int user;
 public Context(){}public Context(android.content.pm.PackageManager p,android.os.UserManager u,int id){packages=p;users=u;user=id;}
 public int checkPermission(String p,int pid,int uid){return 0;}public int getUserId(){return user;}
 public Object getSystemService(String n){return USER_SERVICE.equals(n)?users:null;}
 public android.content.pm.PackageManager getPackageManager(){return packages;}
 public Context createContextAsUser(android.os.UserHandle h,int f){return new Context(packages,users,h.id);}}
