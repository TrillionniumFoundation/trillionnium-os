package android.content;
import java.io.File;
/** Host-only framework root fixture. No production class is shadowed. */
public abstract class Context {
    public abstract Context getApplicationContext();
    public abstract File getFilesDir();
}
