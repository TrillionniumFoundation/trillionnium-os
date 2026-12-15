package android.os;
import android.content.pm.UserInfo;import java.util.*;
public class UserManager {public boolean running=true,unlocked=true,quiet=false;public long serial=10;
 public UserInfo getUserInfo(int id){return new UserInfo(id);}public UserInfo getProfileParent(int id){return new UserInfo(0);}
 public List<UserInfo> getProfiles(int id){return Arrays.asList(new UserInfo(0),new UserInfo(10));}
 public long getSerialNumberForUser(UserHandle h){return h.id==10?serial:0;}public boolean isQuietModeEnabled(UserHandle h){return quiet;}
 public boolean isUserRunning(UserHandle h){return running;}public boolean isUserUnlocked(UserHandle h){return unlocked;}}
