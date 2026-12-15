package android.content.pm;
public class UserInfo {public int id;public boolean partial,preCreated;public String userType;
 public UserInfo(int id){this.id=id;userType=id==10?"android.os.usertype.profile.MANAGED":"android.os.usertype.full.SYSTEM";}
 public boolean isManagedProfile(){return id==10;}public boolean isEnabled(){return true;}}
