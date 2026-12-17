package android.view;
/** Public getter port; optionally accounts for a real elapsed-time cost in validation. */
public final class Display {public static final int DEFAULT_DISPLAY=0;public int id,flags;public String name;public boolean valid=true;public long delayOnce;
 public int getDisplayId(){return id;}public String getName(){return name;}public boolean isValid(){return valid;}
 public int getFlags(){android.os.SystemClock.NOW+=delayOnce;delayOnce=0;return flags;}}
