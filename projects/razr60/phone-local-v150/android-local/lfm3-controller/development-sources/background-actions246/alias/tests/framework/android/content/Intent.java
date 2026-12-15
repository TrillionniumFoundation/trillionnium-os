package android.content;
import java.util.*;
public class Intent {
 public static final String ACTION_MAIN="android.intent.action.MAIN",ACTION_SEND="android.intent.action.SEND";
 public static final String CATEGORY_LAUNCHER="android.intent.category.LAUNCHER",CATEGORY_HOME="android.intent.category.HOME";
 public static final int FLAG_ACTIVITY_NEW_TASK=0x10000000,FLAG_ACTIVITY_MULTIPLE_TASK=0x08000000;
 private ComponentName component;private int flags;private String action,pkg,type;private final Set<String> categories=new LinkedHashSet<String>();
 public Intent(){}public Intent(String a){action=a;}public Intent(Intent i){component=i.component;flags=i.flags;action=i.action;pkg=i.pkg;type=i.type;categories.addAll(i.categories);}
 public Intent setComponent(ComponentName c){component=c;return this;}public ComponentName getComponent(){return component;}
 public Intent setFlags(int v){flags=v;return this;}public Intent addFlags(int v){flags|=v;return this;}public int getFlags(){return flags;}
 public Intent setPackage(String p){pkg=p;return this;}public String getPackage(){return pkg;}
 public Intent addCategory(String c){categories.add(c);return this;}public Set<String> getCategories(){return categories;}
 public String getAction(){return action;}public Intent setAction(String a){action=a;return this;}
 public Intent setType(String t){type=t;return this;}}
